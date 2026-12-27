package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.attack.AttackConfig;
import com.blockforge.chaoscraft.api.attack.AttackType;
import com.blockforge.chaoscraft.api.rig.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.*;

/**
 * One dodge attack in the world: a structure that moves, hurts where its blocks actually are, and
 * can be beaten. The script does the choreography; this draws it and feeds it the players.
 */
public final class RigAttack extends AbstractAttack {

    /** Scoreboard tag on every display these attacks make. */
    public static final String TAG = "chaoscraft_rig";

    /** Players this close to the attack are part of it. */
    private static final double RANGE = 48;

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
    /** Players the attack's chain has hold of. */
    private final Set<UUID> held = new HashSet<>();
    private ModelHost model;
    private boolean broken;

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
            config.defineOption(option.name(), option.value(), option.min(), option.max(), option.label());
        }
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
        renderer = new RigRenderer(origin, script.bones(), step.boxes(), heading,
                List.of("chaoscraft_display", TAG, "cc:" + config.getModeName()), spawnedEntities);
        config.setDurationTicks(script.duration());
        animate(step.frame().figure);
        perform(step);
    }

    /** Keeps the boss model where the script says. If ModelEngine fails, the attack ends: no invisible hits. */
    private void animate(Frame.Figure figure) {
        if (figure == null || broken) return;
        Location at = toWorld(figure.x(), figure.y(), figure.z());
        at.setYaw((float) -Math.toDegrees(heading + figure.yaw()));
        at.setPitch(0);
        try {
            if (model == null) model = ModelHost.spawn(at, script.model(), figure.scale());
            model.follow(at, figure.animation(), figure.since(), figure.speed());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "Could not show the model for " + spec.name(), e);
            broken = true;
            config.setDurationTicks(0);
        }
    }

    @Override
    protected void onTick(int ticksAlive) {
        if (play == null) return;
        stage.intensity = host.intensity();
        float next = host.nextThreat(origin);
        stage.nextThreat = Float.isNaN(next) ? Float.NaN : wrap(next - heading);

        Play.Step step = play.step(ticksAlive, gather());
        int every = Math.max(1, host.updateTicks());
        if (ticksAlive % every == 0) renderer.pose(step.boxes(), heading, every);
        animate(step.frame().figure);
        if (broken) return;
        perform(step);
        holdIn(ticksAlive);
        if (ticksAlive % 4 == 0 && host.coaching()) coach(ticksAlive);
    }

    /** The chain: players this attack is for cannot simply walk away from it. */
    private void holdIn(int tick) {
        Fence fence = spec.harmless() ? null : script.fence(tick);
        if (fence == null) return;
        for (UUID id : involved) {
            Player player = Bukkit.getPlayer(id);
            Actor actor = actors.get(id);
            if (player == null || actor == null || player.isDead() || isExempt(player)
                    || !player.getWorld().equals(origin.getWorld())
                    || player.getGameMode() != GameMode.SURVIVAL && player.getGameMode() != GameMode.ADVENTURE) {
                continue;
            }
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
        // Only an attack that ran its full course counts as dodged
        if (play == null || broken || spec.harmless() || getTicksAlive() < config.getDurationTicks()) return;
        for (UUID id : involved) {
            if (wasHit.contains(id)) continue;
            Player player = Bukkit.getPlayer(id);
            if (player == null || isExempt(player)) continue;
            player.sendActionBar(Component.text("Dodged the " + spec.name() + "!", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 0.5f, 1.6f);
        }
    }

    // ---- Players ----

    /** Everyone near enough to be touched this tick. */
    private List<Actor> gather() {
        List<Actor> near = new ArrayList<>();
        for (Player player : origin.getWorld().getPlayers()) {
            if (player.getGameMode() == GameMode.SPECTATOR || player.isDead()) continue;
            Location at = player.getLocation();
            if (Math.abs(at.getX() - origin.getX()) > RANGE || Math.abs(at.getZ() - origin.getZ()) > RANGE
                    || Math.abs(at.getY() - origin.getY()) > RANGE) {
                continue;
            }
            Actor actor = actorFor(player);
            near.add(actor);
            // Arena pieces such as shrines are there for whoever walks up
            if (spec.kind() == DodgeSpec.Kind.ARENA && !stage.actors.contains(actor)) stage.actors.add(actor);
        }
        // Someone who left an arena piece must not still count as standing in it
        if (spec.kind() == DodgeSpec.Kind.ARENA) {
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

    private void perform(Play.Step step) {
        World world = origin.getWorld();
        double amount = host.particleAmount();
        for (Frame.Cue cue : step.frame().cues) {
            if (cue.kind() == Frame.Cue.Kind.NOTICE) {
                notice(cue.key(), cue.color());
                continue;
            }
            Location at = toWorld(cue.x(), cue.y(), cue.z());
            if (cue.kind() == Frame.Cue.Kind.SOUND) {
                world.playSound(at, cue.key(), SoundCategory.HOSTILE, cue.volume(), cue.pitch());
                continue;
            }
            int count = (int) Math.ceil(cue.count() * amount);
            if (count <= 0) continue;
            double spread = cue.spread();
            if (cue.kind() == Frame.Cue.Kind.DUST) {
                world.spawnParticle(Particle.DUST, at, count, spread, spread, spread, 0,
                        new Particle.DustOptions(Color.fromRGB(cue.color()), cue.volume()), true);
            } else {
                world.spawnParticle(Particle.valueOf(cue.key()), at, count, spread, spread, spread, 0.02,
                        null, true);
            }
        }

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

    private void notice(String text, int colour) {
        Title shown = Title.title(Component.empty(), Component.text(text, TextColor.color(colour)),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(200)));
        for (UUID id : involved) {
            Player player = Bukkit.getPlayer(id);
            if (player != null) player.showTitle(shown);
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
