package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.services.mobspawn.MobSpawnEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.EnderCrystal;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * One dodge attack in the world: a structure that moves, hurts where its blocks actually are, and
 * can be beaten. The script does the choreography; this draws it and feeds it the players.
 */
public final class RigAttack extends AbstractAttack {

    /** Scoreboard tag on every display these attacks make. */
    public static final String TAG = "chaoscraft_rig";
    /** Scoreboard tag on mobs an attack calls in. */
    public static final String MOB_TAG = "chaoscraft_rig_mob";

    /** Players this close to the attack are part of it. */
    private static final double RANGE = 48;
    private static final int MOST_MOBS = 12;
    private static final int MOST_FLOORS = 600;
    private static final int DYING_TICKS = 40;
    /** Further outside than this in one go means a pearl or a teleport: a way out they paid for. */
    private static final float GOT_AWAY = 10;
    /** The fastest an attack slides after someone, blocks a tick: faster than any sprint. */
    private static final float FASTEST_CHASE = 0.8f;

    private final DodgeSpec spec;
    private final RigHost host;
    private final String modePath;
    private final Random random = new Random();

    // Chosen before spawning
    private float heading = Float.NaN;
    private final List<Player> aimed = new ArrayList<>();

    private DodgeScript script;
    private Stage stage;
    private Play play;
    private RigRenderer renderer;
    private Location origin;
    private final Quaternionf turn = new Quaternionf();
    private final Quaternionf unturn = new Quaternionf();
    private final Map<UUID, Actor> actors = new LinkedHashMap<>();
    private final Set<UUID> involved = new LinkedHashSet<>();
    private final Set<UUID> wasHit = new HashSet<>();
    /** Players who have been inside the attack's area, so it keeps up with them or holds them. */
    private final Set<UUID> held = new HashSet<>();
    /** The player it is cutting off right now, or null. */
    private UUID cutting;
    private Vector3f cutFrom;
    private int cutStarted;
    private int cuts;
    /** Ticks in a row that everyone it is after has been outside. */
    private int outside;
    /** Ticks the script has waited while the attack was on its way somewhere else. */
    private int waited;
    private Play.Step shown;
    private ModelHost model;
    private BossFight boss;
    /** The floating words of a puzzle, when the attack has one. */
    private TextDisplay sign;
    private boolean dying;
    private boolean broken;

    /** Painted floor squares by where they are now, each remembering its place in the attack. */
    private final Map<Location, Tile> floors = new LinkedHashMap<>();

    private record Tile(int until, float x, float z, BlockData data) {}

    private final Map<Entity, Integer> mobs = new LinkedHashMap<>();
    private final Map<String, Target> targets = new HashMap<>();
    private final Map<String, Entity> props = new HashMap<>();

    private static final class Target {
        Interaction entity;
        long seen;
        boolean wanted;
    }

    public RigAttack(ChaosCraftPlugin plugin, DodgeSpec spec, String modePath, RigHost host) {
        super(plugin, configFor(spec, modePath));
        this.spec = spec;
        this.host = host;
        this.modePath = modePath;
    }

    private static AttackConfig configFor(DodgeSpec spec, String modePath) {
        AttackType type = switch (spec.kind()) {
            case BLOCK -> AttackType.BLOCK_DISPLAY;
            case ARENA -> AttackType.ENVIRONMENTAL;
            case MODEL -> AttackType.MODEL_ENGINE;
        };
        AttackConfig config = new AttackConfig(spec.id(), type, 1, modePath);
        config.setOptionsOnly(true);
        config.setDesignType(spec.howTo());
        config.setDamage(0);
        config.setDamageRadius(0);
        config.setCooldownTicks(switch (spec.kind()) {
            case BLOCK -> 200;
            case ARENA -> 600;
            case MODEL -> 1200;
        });
        for (DodgeSpec.Option option : spec.options()) {
            config.defineOption(option.name(), option.value(), option.min(), option.max(), option.label(), option.words(),
                    option.help());
        }
        // Before that these hit once and were gone, so an old file's numbers would be far off
        if (spec.category() == DodgeSpec.Category.CLASSIC) config.setOptionsSince(8);
        return config;
    }

    @Override
    public AbstractAttack newInstance() {
        return new RigAttack(plugin, spec, modePath, host);
    }

    public DodgeSpec spec() {
        return spec;
    }

    /** Where it happens (on the floor), once spawned. */
    public Location origin() {
        return origin;
    }

    /** World heading the attack arrives from, once spawned. */
    public float approach() {
        return script == null ? Float.NaN : heading + script.entry();
    }

    /** Everyone it was aimed at. */
    public Set<UUID> involved() {
        return Collections.unmodifiableSet(involved);
    }

    /** Is this one of the simple attacks, that stay and hurt whoever is within their radius? */
    public boolean simple() {
        return spec.category() == DodgeSpec.Category.CLASSIC;
    }

    /** Whether it still takes all of its players' attention, or is only standing about by now. */
    public boolean engaged() {
        if (!isActive()) return false;
        return script == null || script.engagedTicks() >= script.duration()
                || getTicksAlive() - waited < script.engagedTicks();
    }

    /** Asks it to make room for another attack. Most have to be played to the end and ignore this. */
    public void leave() {
        int ticks = isActive() && script != null ? script.leave() : -1;
        if (ticks >= 0) config.setDurationTicks(Math.min(config.getDurationTicks(), getTicksAlive() + ticks));
    }

    public int blockCount() {
        return renderer == null ? 0 : renderer.size();
    }

    /** Can this attack be shown here? A boss needs ModelEngine and its blueprint, or it would be invisible. */
    public boolean ready() {
        if (spec.kind() != DodgeSpec.Kind.MODEL) return true;
        return ModelHost.canShow(spec.script().get().model());
    }

    /** Half hearts one hit takes in amount mode, before round-wide changes. */
    public double damageAmount() {
        return spec.harmless() ? 0 : config.getOption("damage");
    }

    /** Share of max health one hit takes in percent mode, before round-wide changes. */
    public double damagePercent() {
        return spec.harmless() ? 0 : config.getOption("damage-percent");
    }

    public int shacklesPerHit() {
        return spec.harmless() ? 0 : (int) Math.round(config.getOption("shackles"));
    }

    /**
     * Choose who it is for (the first is the target passed to spawn) and where it comes from.
     * A NaN heading means "from where the target is looking", so they can see it coming.
     */
    public void aim(Collection<? extends Player> players, float heading) {
        aimed.clear();
        aimed.addAll(players);
        this.heading = heading;
    }

    // ---- Lifecycle ----

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        script = spec.script().get();
        if (script.model() != null && !ModelHost.canShow(script.model())) {
            plugin.getLogger().warning(spec.name() + " needs ModelEngine with the '" + script.model()
                    + "' blueprint. It was not spawned.");
            config.setDurationTicks(0);
            return;
        }
        origin = floorBelow(center);
        if (Float.isNaN(heading)) heading = target != null ? lookHeading(target) - script.entry() : 0;
        turn.identity().rotateY(heading);
        unturn.set(turn).conjugate();

        // Pieces with no single target (shrines, the orrery) use a stand-in only when nobody is around
        Actor first = target != null ? actorFor(target)
                : !aimed.isEmpty() ? actorFor(aimed.get(0)) : new Actor(new UUID(0, 0));
        stage = new Stage(random, first, tuned()) {
            @Override
            public void release(Actor actor) {
                Player player = Bukkit.getPlayer(actor.id);
                if (player != null) host.release(player);
            }

            @Override
            public int stacks(Actor actor) {
                Player player = Bukkit.getPlayer(actor.id);
                return player == null ? 0 : host.stacks(player);
            }

            @Override
            public float floor(float x, float z, float near) {
                return (float) (floorBelow(toWorld(x, near, z)).getY() - origin.getY());
            }
        };
        if (target != null) involved.add(target.getUniqueId());
        for (Player other : aimed) {
            if (other.equals(target) || !other.getWorld().equals(origin.getWorld())) continue;
            Actor actor = actorFor(other);
            if (!stage.actors.contains(actor)) stage.actors.add(actor);
            involved.add(other.getUniqueId());
        }
        stage.intensity = host.intensity();
        script.init(stage);

        play = new Play(script, script.immunityTicks());
        play.worldCover(this::wallBetween);
        Play.Step step = play.step(0, gather());
        shown = step;
        renderer = new RigRenderer(origin, script.bones(), step.boxes(), heading,
                List.of("chaoscraft_display", TAG, "cc:" + config.getModeName()), spawnedEntities);
        config.setDurationTicks(script.duration());
        animate(step.frame().figure);
        perform(step, 0);
    }

    /** Keeps the boss model where the script says. If ModelEngine fails, the attack ends: no invisible hits. */
    private void animate(Frame.Figure figure) {
        if (figure == null || broken) return;
        Location at = toWorld(figure.x(), figure.y(), figure.z());
        at.setYaw((float) -Math.toDegrees(heading + figure.yaw()));
        at.setPitch(0);
        try {
            if (model == null) {
                if (spec.kind() == DodgeSpec.Kind.MODEL && !spec.harmless()) {
                    boss = new BossFight(at, spec.name(), bossHealth(), config.getOption("hitbox"),
                            List.of("cc:" + config.getModeName()), this::defeated);
                    boss.watch(involved);
                    model = ModelHost.wear(boss.body(), script.model(), figure.scale());
                } else {
                    model = ModelHost.spawn(at, script.model(), figure.scale());
                }
            }
            model.follow(at, figure.animation(), figure.since(), figure.speed());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not show the model for " + spec.name(), e);
            broken = true;
            config.setDurationTicks(0);
        }
    }

    /** More players, more health, so it takes a group about as long as one player alone. */
    private double bossHealth() {
        return config.getOption("health") * (1 + 0.75 * Math.max(0, involved.size() - 1));
    }

    /** The boss was killed: it stops attacking, plays its death and goes. */
    private void defeated() {
        dying = true;
        config.setDurationTicks(getTicksAlive() + DYING_TICKS);
        if (renderer != null) renderer.hide();
        clearExtras();
        Location at = boss.body().getLocation();
        at.getWorld().playSound(at, Sound.ENTITY_WITHER_DEATH, 0.7f, 1.3f);
        at.getWorld().spawnParticle(Particle.EXPLOSION, at.clone().add(0, 1.5, 0), 8, 1, 1, 1, 0, null, true);
        try {
            model.play(script.deathAnimation(), 1f);
        } catch (ReflectiveOperationException | RuntimeException e) {
            plugin.debug("[Boss] No death animation for " + spec.id() + ": " + e.getMessage());
        }
        for (UUID id : boss.fighters()) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1f);
        }
        host.slain(this, boss.fighters());
    }

    @Override
    protected void onTick(int alive) {
        if (play == null || dying) return;
        if (cutting != null) {
            // The script waits until it is up again, so walking out never skips a strike
            waited++;
            config.setDurationTicks(config.getDurationTicks() + 1);
            cutOff(alive - cutStarted, alive - waited);
            return;
        }
        int ticksAlive = alive - waited;
        stage.intensity = host.intensity();
        float next = host.nextThreat(origin);
        stage.nextThreat = Float.isNaN(next) ? Float.NaN : wrap(next - heading);

        strikes();
        Play.Step step = play.step(ticksAlive, gather());
        shown = step;
        int every = Math.max(1, host.updateTicks());
        if (ticksAlive % every == 0) renderer.pose(step.boxes(), heading, every);
        animate(step.frame().figure);
        if (broken || dying) return;
        perform(step, ticksAlive);
        keepUp(ticksAlive);
        expire(ticksAlive);
        if (ticksAlive % 4 == 0 && host.coaching()) coach(ticksAlive);
    }

    /**
     * Walking off is no way out: the attack slides after them or comes up again ahead of them, or,
     * where the chain edge is on, it hauls them back.
     */
    private void keepUp(int tick) {
        if (spec.harmless() || !script.walled() && !script.follows()) return;
        Fence fence = script.leash(tick);
        if (fence == null) return;
        if (script.walled()) holdIn(fence, tick);
        else follow(fence, tick);
    }

    private boolean playing(Player player) {
        return player != null && !player.isDead() && !isExempt(player)
                && player.getWorld().equals(origin.getWorld());
    }

    /** Nobody is stopped, but walking out of the attack's area takes the attack with you. */
    private void follow(Fence fence, int tick) {
        boolean occupied = false;
        Player leaver = null;
        for (UUID id : involved) {
            Player player = Bukkit.getPlayer(id);
            Actor actor = actors.get(id);
            if (actor == null || !playing(player)) continue;
            if (fence.contains(actor.pos.x, actor.pos.z, 0.15f)) {
                held.add(id);
                occupied = true;
            } else if (leaver == null && held.contains(id)) {
                leaver = player;
            }
        }
        // While anyone it is after is still inside, it stays where it is under them
        outside = occupied || leaver == null ? 0 : outside + 1;
        if (outside == 0) return;
        boolean creature = spec.kind() == DodgeSpec.Kind.MODEL;

        Actor actor = actors.get(leaver.getUniqueId());
        Vector3f inside = new Vector3f(actor.pos);
        fence.hold(inside);
        Vector3f gap = new Vector3f(actor.pos).sub(inside);
        gap.y = 0;
        float over = gap.length();
        if (over > GOT_AWAY) {
            held.remove(leaver.getUniqueId());
            return;
        }
        if (over < 1e-3f) return;
        if (script.cutsOff() && !creature && cuts < CutOff.MOST) {
            // Nearly over: not worth coming up again for
            boolean time = script.duration() - tick > CutOff.GRACE * 3;
            if (time && CutOff.due(fence, actor.pos, outside)) startCuttingOff(leaver, actor);
            return;
        }
        // A creature has a pace of its own, but nobody outruns it for good, whatever they drank
        float fastest = creature ? Math.min(FASTEST_CHASE, Math.max(stage.option("keep-up-speed") / 20,
                (float) Math.hypot(actor.velocity.x, actor.velocity.z) * 1.15f)) : FASTEST_CHASE;
        if (over > fastest) gap.mul(fastest / over);
        turn.transform(gap);
        // Up and down hills with them, so a low sweep is still low where they are
        double floor = actor.air < 3 ? leaver.getLocation().getY() - actor.air : origin.getY();
        shift(gap.x, Math.max(-0.5, Math.min(0.5, floor - origin.getY())), gap.z);
        if (tick % 5 == 0) chasing(leaver);
    }

    /** Folds into the floor, to come up again ahead of someone who walked out. */
    private void startCuttingOff(Player leaver, Actor actor) {
        cutting = leaver.getUniqueId();
        cutFrom = new Vector3f(actor.pos);
        cutStarted = getTicksAlive();
        cuts++;
        outside = 0;
        renderer.fold(shown.boxes(), heading, CutOff.FOLD);
        targets(List.of());
        props(List.of());
        if (sign != null && sign.isValid()) sign.setTeleportDuration(0);
        burst(areaMiddle(getTicksAlive() - waited), 30, 0.7f);
    }

    /**
     * One tick of getting from here to there. Everything is drawn folded away while it moves, so
     * nothing is seen flying across the yard.
     *
     * @param age  ticks since it started
     * @param tick where the script is waiting
     */
    private void cutOff(int age, int tick) {
        gather();
        if (age == CutOff.FOLD + 1) land(tick);
        if (age == CutOff.FOLD + CutOff.MOVE) renderer.pose(shown.boxes(), heading, CutOff.RISE);
        // What was about to strike is marked out again while it comes up
        double amount = host.particleAmount();
        if (age > CutOff.FOLD + CutOff.MOVE && age % 4 == 0 && amount > 0) {
            for (Frame.Warning warning : shown.frame().warnings) outline(origin.getWorld(), warning, amount);
        }
        if (age < CutOff.TOTAL) return;
        cutting = null;
        if (sign != null && sign.isValid()) sign.setTeleportDuration(2);
        play.spare(tick + 1 + CutOff.GRACE);
    }

    /** Sets it down ahead of whoever it is after, or back where it was if they are gone or came back. */
    private void land(int tick) {
        Player leaver = Bukkit.getPlayer(cutting);
        Actor actor = actors.get(cutting);
        Fence fence = script.leash(tick);
        if (actor == null || fence == null || !playing(leaver)
                || fence.contains(actor.pos.x, actor.pos.z, 0.15f)) {
            return;
        }
        Vector3f inside = new Vector3f(actor.pos);
        fence.hold(inside);
        // A sprinter gets a little further while it folds away; anything more is a pearl
        if (inside.distance(actor.pos.x, inside.y, actor.pos.z) > GOT_AWAY + 3) {
            held.remove(cutting);
            return;
        }
        Vector3f gap = new Vector3f(actor.pos).sub(CutOff.landing(fence, cutFrom, actor.pos));
        gap.y = 0;
        turn.transform(gap);
        double floor = actor.air < 3 ? leaver.getLocation().getY() - actor.air : origin.getY();
        shift(gap.x, floor - origin.getY(), gap.z);
        burst(areaMiddle(tick), 70, 0.5f);
        leaver.playSound(leaver.getLocation(), Sound.ENTITY_EVOKER_FANGS_ATTACK, SoundCategory.HOSTILE, 0.8f, 0.6f);
    }

    /** The middle of the floor it plays out on, in the world. */
    private Location areaMiddle(int tick) {
        Fence fence = script.fence(tick);
        return fence == null ? origin.clone() : toWorld(fence.x(), 0, fence.z());
    }

    /** Dust thrown up where it sinks or rises. */
    private void burst(Location at, int particles, float pitch) {
        at.getWorld().playSound(at, voice(), SoundCategory.HOSTILE, 1.6f, pitch);
        int count = (int) Math.ceil(particles * host.particleAmount());
        Particle particle = trail();
        if (count > 0 && Effects.showable(particle)) {
            at.getWorld().spawnParticle(particle, at.clone().add(0, 0.3, 0), count, 3, 0.3, 3, 0.05,
                    Effects.data(particle), true);
        }
    }

    /** Moves the whole set: what is drawn now, and where everything from here on is measured from. */
    private void shift(double dx, double dy, double dz) {
        origin = origin.clone().add(dx, dy, dz);
        Vector3f moved = unturn.transform(new Vector3f((float) dx, (float) dy, (float) dz));
        // Where players stand is measured from the set, so their own speed stays true
        for (Actor actor : actors.values()) actor.pos.sub(moved);
        renderer.move(origin);
        if (sign != null && sign.isValid()) sign.teleport(sign.getLocation().add(dx, dy, dz));
        relayFloor();
    }

    /** Something to hear and see while it comes after you, in the mode's own voice. */
    private void chasing(Player player) {
        Location at = player.getLocation().add(0, 0.15, 0);
        at.getWorld().playSound(at, voice(), SoundCategory.HOSTILE, 0.8f, 0.7f);
        int count = (int) Math.ceil(8 * host.particleAmount());
        Particle particle = trail();
        if (count > 0 && Effects.showable(particle)) {
            at.getWorld().spawnParticle(particle, at, count, 0.4, 0.1, 0.4, 0.02, Effects.data(particle), true);
        }
    }

    private Sound voice() {
        return switch (config.getModeName()) {
            case "chain" -> Sound.BLOCK_CHAIN_STEP;
            case "bluemoon" -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
            case "corruption" -> Sound.BLOCK_SCULK_SPREAD;
            case "devilsdream" -> Sound.BLOCK_SOUL_SAND_BREAK;
            case "doom" -> Sound.BLOCK_BASALT_BREAK;
            case "fluffy" -> Sound.ENTITY_SLIME_SQUISH_SMALL;
            case "freezingice" -> Sound.BLOCK_SNOW_BREAK;
            default -> Sound.BLOCK_WOOD_STEP;
        };
    }

    private Particle trail() {
        return switch (config.getModeName()) {
            case "chain" -> Particle.CRIT;
            case "bluemoon" -> Particle.END_ROD;
            case "corruption" -> Particle.REVERSE_PORTAL;
            case "devilsdream" -> Particle.SOUL;
            case "doom" -> Particle.FLAME;
            case "fluffy" -> Particle.CHERRY_LEAVES;
            case "freezingice" -> Particle.SNOWFLAKE;
            default -> Particle.HAPPY_VILLAGER;
        };
    }

    /** The chain edge: players this attack is for are hauled back when they walk out. */
    private void holdIn(Fence fence, int tick) {
        for (UUID id : involved) {
            Player player = Bukkit.getPlayer(id);
            Actor actor = actors.get(id);
            if (actor == null || !playing(player)) continue;
            if (fence.contains(actor.pos.x, actor.pos.z, 0.15f)) {
                held.add(id);
                continue;
            }
            if (!held.contains(id)) continue;
            Vector3f inside = new Vector3f(actor.pos);
            fence.hold(inside);
            Vector3f back = inside.sub(actor.pos);
            back.y = 0;
            float over = back.length();
            // Far outside means a pearl or a teleport: that is a way out they paid for
            if (over > 10) {
                held.remove(id);
                continue;
            }
            if (over < 1e-3f) continue;
            turn.transform(back.normalize(Math.min(0.75f, 0.25f + over * 0.25f)));
            player.setVelocity(new Vector(back.x, Math.min(0, player.getVelocity().getY()), back.z));
            if (tick % 6 == 0) {
                player.playSound(player.getLocation(), Sound.BLOCK_CHAIN_HIT, 1f, 0.7f);
                player.sendActionBar(Component.text("The chain holds you in", NamedTextColor.RED));
            }
        }
    }

    @Override
    protected void onCleanup() {
        if (model != null) {
            model.remove();
            model = null;
        }
        boolean defeated = boss != null && boss.dead();
        if (boss != null) {
            boss.end();
            boss = null;
        }
        clearExtras();
        // Only an attack that ran its full course counts as dodged
        if (play == null || broken || defeated || spec.harmless() || getTicksAlive() < config.getDurationTicks()) return;
        for (UUID id : involved) {
            if (wasHit.contains(id)) continue;
            Player player = Bukkit.getPlayer(id);
            if (player == null || isExempt(player)) continue;
            player.playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 0.5f, 1.6f);
        }
    }

    /** Fake floor blocks, called-in mobs and punch targets. */
    private void clearExtras() {
        floors.keySet().forEach(this::showRealBlock);
        floors.clear();
        mobs.keySet().forEach(Entity::remove);
        mobs.clear();
        targets.values().forEach(t -> {
            if (t.entity != null) t.entity.remove();
        });
        targets.clear();
        props.values().forEach(Entity::remove);
        props.clear();
    }

    // ---- Props: real things shown for effect ----

    private void props(List<Frame.Prop> wanted) {
        if (wanted.isEmpty() && props.isEmpty()) return;
        Set<String> kept = new HashSet<>();
        for (Frame.Prop prop : wanted) {
            Location at = toWorld(prop.x(), prop.y(), prop.z());
            at.setYaw((float) -Math.toDegrees(heading + prop.yaw()));
            float size = Math.max(0.1f, Math.min(6, prop.scale()));
            Entity live = props.get(prop.id());
            if (live == null || !live.isValid()) {
                live = spawnProp(prop.what(), at);
                if (live == null) continue;
                props.put(prop.id(), live);
                spawnedEntities.add(live);
            } else {
                live.teleport(at);
            }
            resize(live, size);
            kept.add(prop.id());
        }
        props.entrySet().removeIf(entry -> {
            if (kept.contains(entry.getKey())) return false;
            entry.getValue().remove();
            return true;
        });
    }

    private Entity spawnProp(String what, Location at) {
        java.util.function.Consumer<Entity> plain = entity -> {
            entity.setPersistent(false);
            entity.setInvulnerable(true);
            entity.setSilent(true);
            entity.setGravity(false);
            entity.addScoreboardTag(BossListener.PROP);
            entity.addScoreboardTag(TAG);
            entity.addScoreboardTag("chaoscraft_display");
            entity.addScoreboardTag("cc:" + config.getModeName());
        };
        World world = at.getWorld();
        if (what.startsWith("item:")) {
            Material material = Material.matchMaterial(what.substring(5));
            if (material == null || !material.isItem()) return null;
            return world.spawn(at, ItemDisplay.class, display -> {
                plain.accept(display);
                display.setItemStack(new ItemStack(material));
                display.setBillboard(Display.Billboard.CENTER);
                display.setBrightness(new Display.Brightness(15, 15));
                display.setTeleportDuration(2);
            });
        }
        if (what.equals("end_crystal")) {
            return world.spawn(at, EnderCrystal.class, crystal -> {
                plain.accept(crystal);
                crystal.setShowingBottom(false);
            });
        }
        if (!what.startsWith("mob:") || !Frame.PROP_MOBS.contains(what.substring(4))) return null;
        EntityType type = EntityType.valueOf(what.substring(4).toUpperCase(Locale.ROOT));
        @SuppressWarnings("unchecked")
        Class<Entity> kind = (Class<Entity>) type.getEntityClass();
        return world.spawn(at, kind, entity -> {
            plain.accept(entity);
            if (entity instanceof LivingEntity living) {
                living.setAI(false);
                living.setCollidable(false);
                living.setRemoveWhenFarAway(true);
            }
        });
    }

    private static void resize(Entity entity, float size) {
        if (entity instanceof ItemDisplay display) {
            if (display.getTransformation().getScale().x != size) {
                display.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(size, size, size), new Quaternionf()));
            }
        } else if (entity instanceof LivingEntity living) {
            AttributeInstance scale = living.getAttribute(Attribute.SCALE);
            if (scale != null && scale.getBaseValue() != size) scale.setBaseValue(size);
        }
    }

    // ---- Players ----

    /** Everyone near enough to be touched this tick. */
    private List<Actor> gather() {
        List<Actor> near = new ArrayList<>();
        boolean shared = spec.kind() != DodgeSpec.Kind.BLOCK;
        for (Player player : origin.getWorld().getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) continue;
            Location at = player.getLocation();
            if (Math.abs(at.getX() - origin.getX()) > RANGE || Math.abs(at.getZ() - origin.getZ()) > RANGE
                    || Math.abs(at.getY() - origin.getY()) > RANGE) {
                continue;
            }
            Actor actor = actorFor(player);
            near.add(actor);
            // Arena pieces and bosses are there for whoever walks up
            if (shared && !stage.actors.contains(actor)) stage.actors.add(actor);
        }
        // Someone who left an arena piece must not still count as standing in it
        if (shared) {
            for (Actor actor : stage.actors) {
                if (actors.containsValue(actor) && !near.contains(actor)) actor.pos.set(1e5f, 0, 1e5f);
            }
        }
        // With nobody around (the console self-test) a stand-in keeps the script company
        return near.isEmpty() && getTargetPlayer() == null ? stage.actors : near;
    }

    private Actor actorFor(Player player) {
        Actor actor = actors.get(player.getUniqueId());
        boolean fresh = actor == null;
        if (fresh) {
            actor = new Actor(player.getUniqueId());
            actors.put(player.getUniqueId(), actor);
        }
        Location at = player.getLocation();
        Vector3f local = unturn.transform(new Vector3f(
                (float) (at.getX() - origin.getX()),
                (float) (at.getY() - origin.getY()),
                (float) (at.getZ() - origin.getZ())));
        if (!fresh) actor.velocity.set(local).sub(actor.pos);
        actor.pos.set(local);
        Vector look = player.getLocation().getDirection();
        Vector3f eyes = unturn.transform(new Vector3f((float) look.getX(), 0, (float) look.getZ()));
        eyes.y = 0;
        if (eyes.lengthSquared() > 1e-4f) actor.facing.set(eyes.normalize());
        actor.sneaking = player.isSneaking() && !player.isFlying();
        actor.air = heightAboveFloor(at);
        if (!fresh) actor.settle();
        return actor;
    }

    private static float heightAboveFloor(Location feet) {
        Location from = feet.clone().add(0, 0.1, 0);
        RayTraceResult below = from.getWorld().rayTraceBlocks(from, new Vector(0, -1, 0), 6,
                FluidCollisionMode.NEVER, true);
        if (below == null) return 6;
        return (float) Math.max(0, feet.getY() - below.getHitPosition().getY());
    }

    private static Location floorBelow(Location center) {
        Location from = center.clone().add(0, 3, 0);
        RayTraceResult below = from.getWorld().rayTraceBlocks(from, new Vector(0, -1, 0), 16,
                FluidCollisionMode.ALWAYS, true);
        Location floor = center.clone();
        if (below != null) floor.setY(below.getHitPosition().getY());
        return floor;
    }

    private boolean wallBetween(Vector3f eye, Actor actor) {
        Player player = Bukkit.getPlayer(actor.id);
        if (player == null) return false;
        Location from = toWorld(eye.x, eye.y, eye.z);
        Location chest = player.getLocation().add(0, player.getHeight() * 0.6, 0);
        Vector line = chest.toVector().subtract(from.toVector());
        double length = line.length();
        if (length < 0.1) return false;
        return from.getWorld().rayTraceBlocks(from, line.multiply(1 / length), length,
                FluidCollisionMode.NEVER, true) != null;
    }

    public static float lookHeading(Player player) {
        return (float) -Math.toRadians(player.getLocation().getYaw());
    }

    // ---- What happens each tick ----

    private void perform(Play.Step step, int tick) {
        World world = origin.getWorld();
        double amount = host.particleAmount();
        Frame frame = step.frame();
        for (Frame.Cue cue : frame.cues) {
            if (cue.kind() == Frame.Cue.Kind.NOTICE) {
                if (host.coaching()) notice(cue.key(), cue.color());
                continue;
            }
            if (cue.kind() == Frame.Cue.Kind.TALLY) continue;
            Location at = toWorld(cue.x(), cue.y(), cue.z());
            if (cue.kind() == Frame.Cue.Kind.SIGN) {
                sign(at, cue.key(), cue.color());
                continue;
            }
            if (cue.kind() == Frame.Cue.Kind.SOUND) {
                String sound = Effects.sound(cue.key());
                if (sound != null) world.playSound(at, sound, SoundCategory.HOSTILE, cue.volume(), cue.pitch());
                continue;
            }
            if (cue.kind() == Frame.Cue.Kind.LIGHTNING) {
                world.strikeLightningEffect(at);
                continue;
            }
            int count = (int) Math.ceil(cue.count() * amount);
            if (count <= 0) continue;
            double spread = cue.spread();
            if (cue.kind() == Frame.Cue.Kind.DUST) {
                world.spawnParticle(Particle.DUST, at, count, spread, spread, spread, 0,
                        new Particle.DustOptions(Color.fromRGB(cue.color()), cue.volume()), true);
            } else {
                Particle particle = Particle.valueOf(cue.key());
                if (!Effects.showable(particle)) continue;
                world.spawnParticle(particle, at, count, spread, spread, spread, 0.02, Effects.data(particle), true);
            }
        }
        if (tick % 4 == 0 && amount > 0) {
            for (Frame.Warning warning : frame.warnings) outline(world, warning, amount);
        }
        for (Frame.Push push : frame.pushes) push(push, step);
        for (Frame.Affect affect : frame.affects) affect(affect);
        for (Frame.Ground ground : frame.grounds) fakeFloor(ground, tick);
        for (Frame.Summon summon : frame.summons) summon(summon, tick);
        targets(frame.targets);
        props(frame.props);

        for (Actor actor : step.touched()) {
            Player player = Bukkit.getPlayer(actor.id);
            if (player == null || spec.harmless()) continue;
            wasHit.add(actor.id);
            if (isExempt(player)) {
                player.sendActionBar(Component.text("The " + spec.name() + " would have hit you", NamedTextColor.GOLD));
            } else {
                host.hit(player, this);
            }
        }
    }

    private void outline(World world, Frame.Warning warning, double amount) {
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(warning.color()), 1.1f);
        List<float[]> points = Outline.points(warning.zone());
        int skip = amount >= 1 ? 1 : (int) Math.round(1 / amount);
        for (int i = 0; i < points.size(); i += skip) {
            float[] p = points.get(i);
            world.spawnParticle(Particle.DUST, toWorld(p[0], p[1] + warning.y(), p[2]), 1, 0, 0, 0, 0, dust, true);
        }
    }

    private void push(Frame.Push push, Play.Step step) {
        Vector3f away = turn.transform(new Vector3f(push.vx(), 0, push.vz()));
        for (UUID id : actors.keySet()) {
            Actor actor = actors.get(id);
            Player player = Bukkit.getPlayer(id);
            if (player == null || isExempt(player) || actor.distanceXZ(push.x(), push.z()) > push.radius()) continue;
            double up = push.vy() > 0 ? push.vy() : player.getVelocity().getY();
            player.setVelocity(new Vector(away.x, up, away.z));
        }
    }

    private void affect(Frame.Affect affect) {
        for (Map.Entry<UUID, Actor> entry : actors.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || isExempt(player)
                    || entry.getValue().distanceXZ(affect.x(), affect.z()) > affect.radius()) {
                continue;
            }
            host.affect(player, affect.key(), affect.value());
        }
    }

    // ---- Fake floor blocks ----

    private void fakeFloor(Frame.Ground ground, int tick) {
        Block block = surface(toWorld(ground.x(), 0, ground.z()));
        if (block == null || floors.size() >= MOST_FLOORS && !floors.containsKey(block.getLocation())) return;
        BlockData data = RigRenderer.block(ground.block());
        paint(block.getLocation(), data);
        floors.put(block.getLocation(), new Tile(tick + Math.max(1, ground.ticks()), ground.x(), ground.z(), data));
    }

    private void paint(Location location, BlockData data) {
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 4096) player.sendBlockChange(location, data);
        }
    }

    /** Painted squares slide along with the set, so none are left behind to mislead. */
    private void relayFloor() {
        if (floors.isEmpty()) return;
        Map<Location, Tile> moved = new LinkedHashMap<>();
        for (Tile tile : floors.values()) {
            Block block = surface(toWorld(tile.x(), 0, tile.z()));
            if (block != null) moved.put(block.getLocation(), tile);
        }
        for (Location old : floors.keySet()) {
            if (!moved.containsKey(old)) showRealBlock(old);
        }
        moved.forEach((location, tile) -> {
            Tile there = floors.get(location);
            if (there == null || !there.data().equals(tile.data())) paint(location, tile.data());
        });
        floors.clear();
        floors.putAll(moved);
    }

    /** The solid block you would stand on around the attack's floor height, or null. */
    private Block surface(Location at) {
        World world = at.getWorld();
        int top = origin.getBlockY() + 2;
        for (int y = top; y >= top - 7; y--) {
            Block block = world.getBlockAt(at.getBlockX(), y, at.getBlockZ());
            if (block.getType().isSolid() && !block.getRelative(BlockFace.UP).getType().isSolid()) return block;
        }
        return null;
    }

    private void showRealBlock(Location location) {
        BlockData real = location.getBlock().getBlockData();
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(location) <= 4096) player.sendBlockChange(location, real);
        }
    }

    private void expire(int tick) {
        floors.entrySet().removeIf(entry -> {
            if (entry.getValue().until() > tick) return false;
            showRealBlock(entry.getKey());
            return true;
        });
        mobs.entrySet().removeIf(entry -> {
            if (entry.getValue() > tick && entry.getKey().isValid()) return false;
            entry.getKey().remove();
            return true;
        });
    }

    // ---- Called-in mobs ----

    private void summon(Frame.Summon summon, int tick) {
        if (mobs.size() >= MOST_MOBS || plugin.getMobSpawnService() == null) return;
        String[] parts = summon.mob().split(":", 2);
        if (parts.length != 2) return;
        MobSpawnEntry.MobType type = switch (parts[0]) {
            case "mythicmobs" -> MobSpawnEntry.MobType.MYTHICMOBS;
            case "custom" -> MobSpawnEntry.MobType.CUSTOM;
            default -> MobSpawnEntry.MobType.VANILLA;
        };
        Location at = toWorld(summon.x(), summon.y(), summon.z());
        Entity spawned = plugin.getMobSpawnService().spawnFromEntry(
                new MobSpawnEntry(parts[1], type, 1, 1, 1, 1, 1), at);
        if (spawned == null) return;
        spawned.addScoreboardTag(MOB_TAG);
        spawned.addScoreboardTag("cc:" + config.getModeName());
        spawned.setPersistent(false);
        mobs.put(spawned, tick + Math.max(1, summon.ticks()));
    }

    // ---- Things to punch ----

    private void targets(List<Frame.Target> wanted) {
        if (wanted.isEmpty() && targets.isEmpty()) return;
        targets.values().forEach(t -> t.wanted = false);
        for (Frame.Target target : wanted) {
            Location at = toWorld(target.x(), target.y() - target.radius(), target.z());
            Target live = targets.computeIfAbsent(target.id(), id -> new Target());
            live.wanted = true;
            if (live.entity == null || !live.entity.isValid()) {
                live.entity = origin.getWorld().spawn(at, Interaction.class, entity -> {
                    entity.setPersistent(false);
                    entity.setInteractionWidth(target.radius() * 2);
                    entity.setInteractionHeight(target.radius() * 2);
                    entity.setResponsive(true);
                    entity.addScoreboardTag(TAG);
                    entity.addScoreboardTag("chaoscraft_display");
                    entity.addScoreboardTag("cc:" + config.getModeName());
                });
                spawnedEntities.add(live.entity);
            } else {
                live.entity.teleport(at);
            }
        }
        targets.values().removeIf(t -> {
            if (t.wanted) return false;
            if (t.entity != null) t.entity.remove();
            return true;
        });
    }

    /** Tells the script about punches since the last tick. */
    private void strikes() {
        for (Map.Entry<String, Target> entry : targets.entrySet()) {
            Target target = entry.getValue();
            if (target.entity == null || !target.entity.isValid()) continue;
            Interaction.PreviousInteraction punch = target.entity.getLastAttack();
            if (punch == null || punch.getTimestamp() == target.seen) continue;
            target.seen = punch.getTimestamp();
            Player player = Bukkit.getPlayer(punch.getPlayer().getUniqueId());
            Actor actor = player == null ? null : actors.get(player.getUniqueId());
            if (actor == null) continue;
            script.onStrike(entry.getKey(), actor);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_STRONG, 1f, 1f);
            target.entity.getWorld().spawnParticle(Particle.CRIT, target.entity.getLocation().add(0, 0.5, 0), 12,
                    0.3, 0.3, 0.3, 0.1, null, true);
        }
    }

    private void sign(Location at, String text, int colour) {
        if (sign == null || !sign.isValid()) {
            sign = origin.getWorld().spawn(at, TextDisplay.class, entity -> {
                entity.setPersistent(false);
                entity.setBillboard(Display.Billboard.CENTER);
                entity.setSeeThrough(true);
                entity.setTeleportDuration(2);
                entity.setBrightness(new Display.Brightness(15, 15));
                entity.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                        new Vector3f(2.5f, 2.5f, 2.5f), new Quaternionf()));
                entity.addScoreboardTag(TAG);
                entity.addScoreboardTag("chaoscraft_display");
                entity.addScoreboardTag("cc:" + config.getModeName());
            });
            spawnedEntities.add(sign);
        }
        sign.text(Component.text(text, TextColor.color(colour)));
    }

    private void notice(String text, int colour) {
        Component shown = Component.text(text, TextColor.color(colour));
        for (UUID id : involved) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.sendActionBar(shown);
        }
    }

    private void coach(int tick) {
        for (Actor actor : actors.values()) {
            if (!involved.contains(actor.id)) continue;
            Player player = Bukkit.getPlayer(actor.id);
            if (player == null) continue;
            String tip = script.coach(tick, actor).tip();
            if (!tip.isEmpty()) player.sendActionBar(Component.text(tip, NamedTextColor.YELLOW));
        }
    }

    // ---- Debug mode ----

    @Override
    protected Location debugSpot() {
        return (origin == null ? getCenter() : origin).clone().add(0, 4, 0);
    }

    /** The same as {@link #debugInfo}, on one line for the console. */
    public String describe() {
        return spec.name() + " (" + spec.id() + "): " + String.join(", ", facts());
    }

    /** What kind of attack it is and what it does right now, difficulty included, a line each. */
    public List<String> facts() {
        return AttackFacts.of(spec, tuned(), config.isPercentDamage(), host.damageOf(this));
    }

    /** What kind of attack this is, what it does to people and what it does about them walking off. */
    @Override
    protected Component debugInfo() {
        List<String> lines = facts();
        Component text = Component.text(lines.get(0), simple() ? NamedTextColor.RED : NamedTextColor.GOLD)
                .append(Component.newline())
                .append(Component.text(spec.name() + " (" + spec.id() + ")", NamedTextColor.WHITE));
        for (String line : lines.subList(1, lines.size())) {
            text = text.append(Component.newline()).append(Component.text(line, NamedTextColor.YELLOW));
        }
        return text;
    }

    // ---- Coordinates and tuning ----

    private Location toWorld(float x, float y, float z) {
        Vector3f turned = turn.transform(new Vector3f(x, y, z));
        return origin.clone().add(turned.x, turned.y, turned.z);
    }

    private Map<String, Double> tuned() {
        Map<String, Double> values = new LinkedHashMap<>();
        config.getOptions().forEach((name, option) -> values.put(name,
                Math.max(option.min(), Math.min(option.max(), host.tune(name, option.value())))));
        return values;
    }

    private static float wrap(float angle) {
        float a = (float) (angle % (Math.PI * 2));
        if (a > Math.PI) a -= (float) (Math.PI * 2);
        if (a < -Math.PI) a += (float) (Math.PI * 2);
        return a;
    }
}
