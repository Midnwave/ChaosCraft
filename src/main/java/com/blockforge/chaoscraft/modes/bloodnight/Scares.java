package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.dodge.ModelHost;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Frights, each only for one player: a breath right behind them, one step too many, it standing there for as long as they
 * blink, and their own heart. Most of the time nothing comes of them.
 */
final class Scares {
    private enum Fright {
        BREATH(BloodSetting.BREATH), BLINKS(BloodSetting.BLINKS), STEP(BloodSetting.STEP_BEHIND);

        final BloodSetting setting;

        Fright(BloodSetting setting) {
            this.setting = setting;
        }
    }

    private static final String TAG = "chaoscraft_breath";
    /** When it is scary enough already the next one waits for so many ticks. */
    private static final int WAITS = 100;

    /** So loud their own heart has to be after they have run until they hear it, and up to this fast it gets then, next to the fastest. */
    private static final double TIRED_FROM = 0.35, TIRED = 13 / 9.0;

    /** How far behind their head it breathes, in blocks, how many ticks later, and how long it stays there. */
    private static final double BEHIND = 1.1;
    private static final int BREATHES = 24;
    static final int BREATH = 70;
    /** The song stops so many ticks before it goes on again. */
    private static final int HUSHED = 95;

    /** Ticks somebody has to walk before it takes one step too many, how much later that is, and for how long it waits for them to stop. */
    private static final int WALKS = 40, LATE = 8, LISTENS = 500;
    private static final double STEP_BEHIND = 2.3;
    private static final float STEP_LOUD = 1.1f, STEP_LOW = 0.85f;

    /** Three blinks, so many ticks apart, each so long. It is there a little after they begin. */
    private static final int BLINKS = 3, BETWEEN = 25, BLINK = 5, THERE = 2;
    /** So far ahead of them it stands the first two times, and no higher or lower than so many blocks. */
    private static final List<BloodSetting> STANDS = List.of(BloodSetting.BLINKS_FIRST, BloodSetting.BLINKS_THEN);
    private static final int LEVEL = 5;
    /** How much of it they have to be able to see, and how high that is, in blocks. */
    private static final double SEEN = 0.4, CHEST = 7;

    /** Its laugh seems to come from no further away than this, in blocks. */
    private static final double LAUGHS_FROM = 13;

    /** What goes on with one player. */
    private static final class Nerves {
        final Hider hider;
        /** When the next fright comes, and until when it waits for them to stop. */
        int next, listens = -1;
        int heart, walked, stepIn;
        /** Where it breathes, or null, and for how many ticks it has. */
        ItemDisplay breath;
        int breathed;
        /** For how many ticks they have been blinking, or -1, where it stands each time, and what they see of it. */
        int blinked = -1;
        List<Location> stands;
        ModelHost figure;

        Nerves(Hider hider) {
            this.hider = hider;
        }
    }

    private final Stealth stealth;
    private final BloodNightMode mode;
    private final BloodConfig config;
    private final Random random;
    private final Map<UUID, Nerves> all = new HashMap<>();
    /** For whom the song has stopped and where it goes on, in percent, and what plays for them instead of it since then. Also those who are out by now. */
    private final Map<Player, Integer> hushed = new HashMap<>();
    private final Map<Player, String> parts = new HashMap<>();

    Scares(Stealth stealth) {
        this.stealth = stealth;
        this.mode = stealth.mode();
        this.config = stealth.config();
        this.random = stealth.random();
    }

    void tick() {
        all.values().removeIf(nerves -> {
            if (stealth.hider(nerves.hider.id) == nerves.hider) return false;
            calm(nerves);
            return true;
        });
        for (Hider hider : stealth.hiders()) {
            Nerves nerves = nerves(hider);
            beat(nerves);
            breathe(nerves);
            step(nerves);
            blink(nerves);
            if (stealth.age() >= nerves.next && !hider.safe) frighten(nerves);
        }
        hush();
    }

    private Nerves nerves(Hider hider) {
        return all.computeIfAbsent(hider.id, id -> {
            Nerves nerves = new Nerves(hider);
            nerves.next = stealth.age() + pause();
            return nerves;
        });
    }

    private int pause() {
        double every = config.ticks(BloodSetting.SCARE_EVERY), varies = config.number(BloodSetting.SCARE_VARIES);
        return every <= 0 ? WAITS : (int) (every * (1 - varies + random.nextDouble() * 2 * varies));
    }

    private double distance(Hider hider) {
        return stealth.giant().isUp() ? stealth.giant().distance(hider.at) : Double.MAX_VALUE;
    }

    private void frighten(Nerves nerves) {
        if (config.number(BloodSetting.SCARE_EVERY) <= 0) {
            nerves.next += WAITS;
            return;
        }
        if (stealth.stalker().prey() == nerves.hider || distance(nerves.hider) < config.number(BloodSetting.SCARE_CLOSE) || nerves.breath != null || hushed.containsKey(nerves.hider.player)) {
            nerves.next = stealth.age() + WAITS;
            return;
        }
        nerves.next = stealth.age() + pause();
        List<Fright> frights = new ArrayList<>(List.of(Fright.values()));
        Collections.shuffle(frights, random);
        for (Fright fright : frights) {
            if (!config.on(fright.setting)) continue;
            boolean works = switch (fright) {
                case BREATH -> {
                    breathe(nerves.hider.player);
                    yield true;
                }
                case STEP -> {
                    nerves.listens = stealth.age() + LISTENS;
                    yield true;
                }
                case BLINKS -> blinks(nerves);
            };
            if (works) return;
        }
    }

    // ---- Their own heart ----

    private void beat(Nerves nerves) {
        if (--nerves.heart > 0 || !config.on(BloodSetting.HEARTBEAT)) return;
        double close = config.number(BloodSetting.HEARTBEAT_CLOSE), from = Math.max(close + 0.01, config.number(BloodSetting.HEARTBEAT_FROM));
        double near = Math.clamp(1 - (distance(nerves.hider) - close) / (from - close), 0, 1), tired = nerves.hider.tired;
        if (near <= 0 && tired < TIRED_FROM) return;
        int slowest = config.ticks(BloodSetting.HEARTBEAT_SLOWEST), fastest = config.ticks(BloodSetting.HEARTBEAT_FASTEST);
        double every = slowest + (fastest - slowest) * near;
        if (tired >= TIRED_FROM) every = Math.min(every, slowest + (fastest * TIRED - slowest) * tired);
        nerves.heart = (int) every;
        String heart = config.text(Text.HEARTBEAT);
        if (!heart.isBlank()) nerves.hider.player.playSound(nerves.hider.player, heart, SoundCategory.MASTER, (float) Math.max(0.2 + 0.8 * near, 0.5 * tired), 1);
    }

    // ---- The breath ----

    /** One slow breath right behind somebody. It stays there, however they turn. */
    void breathe(Player player) {
        Nerves nerves = all.get(player.getUniqueId());
        if (nerves == null || nerves.breath != null) return;
        nerves.breathed = 0;
        nerves.breath = mode.world().spawn(behind(player, BEHIND), ItemDisplay.class, nothing -> {
            nothing.setVisibleByDefault(false);
            nothing.setPersistent(false);
            nothing.addScoreboardTag(TAG);
        });
        // A sound can only stay with something that is there for them
        player.showEntity(mode.plugin(), nerves.breath);
    }

    private void breathe(Nerves nerves) {
        if (nerves.breath == null) return;
        Player player = nerves.hider.player;
        nerves.breath.teleport(behind(player, BEHIND));
        nerves.breathed++;
        String breath = config.text(Text.BREATH);
        if (nerves.breathed == BREATHES && !breath.isBlank()) player.playSound(nerves.breath, breath, SoundCategory.MASTER, 1.5f, 1);
        if (nerves.breathed < BREATHES + BREATH) return;
        nerves.breath.remove();
        nerves.breath = null;
    }

    /** So many blocks behind somebody's head. */
    private static Location behind(Player player, double blocks) {
        Location head = player.getEyeLocation();
        double yaw = Math.toRadians(head.getYaw());
        head.setPitch(0);
        return head.add(Math.sin(yaw) * blocks, 0, -Math.cos(yaw) * blocks);
    }

    /** Twice in the song it stops for some of them, one breath can be heard, and it goes on. */
    private void hush() {
        int length = mode.songLength(), at = mode.sung();
        if (at < 0 || !config.on(BloodSetting.BREATH) || !BloodPack.STEALTH_SONG.equals(BloodPack.file(config.text(Text.STEALTH_SONG)))) return;
        for (int part : BloodPack.GOES_ON) {
            int goesOn = length * part / 100;
            if (at == goesOn - HUSHED) {
                for (Nerves nerves : all.values()) {
                    if (nerves.hider.safe || stealth.stalker().prey() == nerves.hider || random.nextDouble() >= config.number(BloodSetting.BREATH_SOME)) continue;
                    Player player = nerves.hider.player;
                    mode.plugin().getMusicManager().stopFor(player);
                    stopPart(player);
                    hushed.put(player, part);
                    breathe(player);
                }
            } else if (at == goesOn) {
                hushed.forEach((player, where) -> {
                    String rest = config.text(Text.STEALTH_SONG) + "_" + where;
                    parts.put(player, rest);
                    player.playSound(player.getLocation(), rest, SoundCategory.MASTER, 1, 1);
                });
                hushed.clear();
            }
        }
    }

    private void stopPart(Player player) {
        String part = parts.remove(player);
        if (part != null) player.stopSound(part, SoundCategory.MASTER);
    }

    // ---- One step too many ----

    private void step(Nerves nerves) {
        if (nerves.stepIn > 0 && --nerves.stepIn == 0) stepBehind(nerves.hider);
        if (nerves.listens < stealth.age()) return;
        if (nerves.hider.isGoing()) {
            nerves.walked++;
            return;
        }
        if (nerves.walked >= WALKS) {
            nerves.stepIn = LATE;
            nerves.listens = -1;
        }
        nerves.walked = 0;
    }

    private void stepBehind(Hider hider) {
        Location from = behind(hider.player, STEP_BEHIND);
        from.setY(hider.at.getY());
        String step = config.text(Text.STEP_BEHIND);
        if (step.isBlank()) {
            BlockState ground = stealth.land().state(hider.at.getBlockX(), (int) Math.floor(hider.at.getY() - 0.1), hider.at.getBlockZ());
            if (ground == null || ground.isAir()) return;
            step = ground.getSoundType().getStepSound().location().toString();
        }
        hider.player.playSound(from, step, SoundCategory.MASTER, STEP_LOUD, STEP_LOW);
    }

    // ---- Three blinks ----

    /** @return whether there is room in front of them for that */
    private boolean blinks(Nerves nerves) {
        Player player = nerves.hider.player;
        if (nerves.hider.roofed || nerves.blinked >= 0 || mode.plugin().getFlashing().isOff(player)) return false;
        List<Location> stands = new ArrayList<>();
        Location head = nerves.hider.head();
        double yaw = Math.toRadians(head.getYaw());
        for (BloodSetting stand : STANDS) {
            double far = config.number(stand);
            Location at = head.clone().add(-Math.sin(yaw) * far, 0, Math.cos(yaw) * far);
            at.setY(stealth.land().ground(at.getBlockX(), at.getBlockZ()) + 1);
            if (Math.abs(at.getY() - nerves.hider.at.getY()) > LEVEL) return false;
            if (stealth.senses().through(head, at.getX(), at.getY() + CHEST, at.getZ()) < SEEN) return false;
            at.setYaw(head.getYaw() + 180);
            at.setPitch(0);
            stands.add(at);
        }
        nerves.stands = stands;
        nerves.blinked = 0;
        return true;
    }

    private void blink(Nerves nerves) {
        if (nerves.blinked < 0) return;
        Player player = nerves.hider.player;
        int which = nerves.blinked / BETWEEN, since = nerves.blinked % BETWEEN;
        if (since == 0) mode.hud().blink(player, BLINK);
        if (since == THERE) {
            if (which < STANDS.size()) stand(nerves, nerves.stands.get(which));
            else vanish(nerves);
            mode.hud().burst(player, 1 + which, BLINK);
        }
        if (++nerves.blinked > (BLINKS - 1) * BETWEEN + THERE) nerves.blinked = -1;
    }

    /** Only they see it there. */
    private void stand(Nerves nerves, Location at) {
        try {
            if (nerves.figure != null) {
                nerves.figure.to(at, at.getYaw(), 0);
            } else if (nerves.hider.player.isConnected() && ModelHost.canShow(GiantMoves.MODEL)) {
                nerves.figure = ModelHost.spawnFor(nerves.hider.player, at, GiantMoves.MODEL, (float) config.number(BloodSetting.GIANT_SIZE));
                nerves.figure.play(Pose.IDLE.id(), 0, 1);
                new Glow(nerves.figure, config).tick(at);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            mode.plugin().getLogger().log(Level.WARNING, "[Blood Night] The giant cannot be shown to one player", e);
            vanish(nerves);
        }
    }

    private static void vanish(Nerves nerves) {
        if (nerves.figure != null) nerves.figure.remove();
        nerves.figure = null;
    }

    // ---- The laugh ----

    /** It is about to search somewhere: whoever is close to that and in the dark hears it laugh. @param from where it is */
    void laugh(Location around, Location from) {
        if (!config.on(BloodSetting.LAUGHS)) return;
        double within = config.number(BloodSetting.LAUGHS_WITHIN), dark = config.whole(BloodSetting.LAUGHS_DARK);
        for (Hider hider : stealth.hiders()) {
            Location head = hider.head();
            if (hider.safe || hider.distance(around) > within || brightness(head) > dark) continue;
            double far = head.distance(from);
            Location laughs = far <= LAUGHS_FROM ? from : head.clone().add(from.toVector().subtract(head.toVector()).multiply(LAUGHS_FROM / far));
            for (Noise noise : Noise.of(config.text(Text.LAUGH_BACKWARDS))) noise.play(hider.player, laughs, 0);
        }
    }

    private int brightness(Location at) {
        return stealth.land().level.getMaxLocalRawBrightness(new BlockPos(at.getBlockX(), at.getBlockY(), at.getBlockZ()));
    }

    // ---- The end of it ----

    private static void calm(Nerves nerves) {
        if (nerves.breath != null) nerves.breath.remove();
        nerves.breath = null;
        vanish(nerves);
    }

    void clear() {
        all.values().forEach(Scares::calm);
        all.clear();
        for (Player player : List.copyOf(parts.keySet())) stopPart(player);
        hushed.clear();
    }
}
