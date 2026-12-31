package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.test.Script;
import com.blockforge.chaoscraft.api.test.StandIn;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import io.papermc.paper.math.Position;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;

import java.util.ArrayList;
import java.util.List;

/** Each of its attacks has an answer: whoever knows it gets away, and whoever does nothing is hit. */
final class AttackScenes {
    private static final String PART = "attacks";

    private AttackScenes() {}

    static List<Scene> all() {
        return List.of(new ClawSweep(), new Stomp(), new OverheadClaw(), new Bite(), new TunnelClaw(), new TunnelBite(), new Slam(), new Arms(), new Glass(),
                new Thrown(), new Ceiling(), new ThinTower(), new RunOver(), new Hand());
    }

    /** Blocks as the giant sees them, from the first to the last one: to its right (less than 0 is to its left), above its feet, and ahead of it. */
    private record Box(int left, int right, int low, int high, int near, int far) {}

    /** Something that has to be broken in the end. @param were how many blocks of it there were */
    private record Broken(String name, Box box, Block of, int were) {}

    /**
     * One attack, first at somebody who does nothing about it and then at somebody who knows what to do, and all of that once more
     * when it is as big as its model was made. It stands at home on a wide floor with nothing else around it and looks south.
     */
    abstract static class Duel extends Scene {
        static final double MADE = 1;
        /** How far the floor goes to each side, and so high over it everything is taken away, in blocks. */
        private static final int SIDE = 16, HIGH = 26;
        /** Ticks until it stands there, and how long an attack can be. */
        private static final int SETTLES = 5, LONGEST = 20 * SECOND;
        /** How far somebody gets in a tick. */
        static final double STEP = SPRINTS / SECOND;

        final String attack;
        private final Stance stance;
        /** How big it is right now. */
        double size;
        StandIn careless, clever;
        private final List<Broken> breaks = new ArrayList<>();
        private GiantAttack runs;
        private int now, since;

        Duel(String attack, String title) {
            this(attack, title, Stance.UPRIGHT);
        }

        Duel(String attack, String title, Stance stance) {
            super(PART, title, true);
            this.attack = attack;
            this.stance = stance;
        }

        @Override
        boolean leads() {
            return true;
        }

        @Override
        List<StandIn> cast() {
            onlyChase();
            on(BloodSetting.GIANT_SIZE, BloodSetting.BREAKS, BloodSetting.MERCY, BloodSetting.TELEPORTS, BloodSetting.FULL_TUNNEL, BloodSetting.FULL_WIDTH,
                    BloodSetting.FULL_HEIGHT, BloodSetting.FLAT_TUNNEL, BloodSetting.FLAT_WIDTH, BloodSetting.FLAT_HEIGHT);
            return List.of(careless = new StandIn("Careless", home), clever = new StandIn("Clever", home));
        }

        @Override
        void write(Script script) {
            chase(script);
            for (double size : new double[] {BloodSetting.GIANT_SIZE.field().fallback(), MADE}) plays(script, size);
        }

        /** Both of them, with a giant of that size. */
        void plays(Script script, double size) {
            round(script, careless, false, size);
            round(script, clever, true, size);
        }

        // ---- What each of them is about ----

        /** Puts up what is around them. @param knows they know what to do */
        void builds(boolean knows) {}

        /** Where they are when it begins. */
        abstract Location stands(boolean knows);

        /** What they do, every tick. @param now ticks since it began */
        void acts(StandIn who, boolean knows, int now) {}

        /** Looks at what has come of it. */
        void after(StandIn who, boolean knows) {}

        /** Does it hurt anybody at all? */
        boolean hurts() {
            return true;
        }

        // ---- One round ----

        final void round(Script script, StandIn who, boolean knows, double size) {
            script.then(() -> {
                this.size = size;
                careless.at(away());
                clever.at(away());
                breaks.clear();
                fill(new Box(-SIDE, SIDE, -1, -1, -SIDE, SIDE), Blocks.STONE);
                fill(new Box(-SIDE, SIDE, 0, HIGH, -SIDE, SIDE), Blocks.AIR);
                mode.giant().size(size);
                mode.giant().breakOut(home, stance, Text.BIG_SCREAM);
            }).pause(SETTLES).then(() -> {
                builds(knows);
                who.at(stands(knows));
                who.heard.clear();
                who.sees.clear();
                since = test.hits().size();
                now = 0;
                // As it is at first, and not as staff have made it
                GiantAttack usual = Strikes.all(mode).stream().filter(one -> one.getId().equals(attack)).findFirst().orElseThrow();
                if (!knows && hurts() && usual.isItself() && !usual.fits(mode.strikes().aim(who.player), who.player)) wrong("it would never do that by itself to somebody who is there");
                runs = mode.strikes().begin(usual, who.player);
            }).until(LONGEST, "it never gets done with it", () -> {
                acts(who, knows, now++);
                return !runs.isActive();
            }).then(() -> {
                boolean hit = wasHit(who, since);
                if (hit && !hurts()) wrong("it hits somebody, and it should not do that by itself");
                else if (hit && knows) wrong("it hits somebody who does the right thing");
                else if (!hit && !knows && hurts()) wrong("it does not hit somebody who does nothing about it");
                for (Broken one : breaks) if (count(one.box, one.of) == one.were) wrong("it does not break " + one.name);
                after(who, knows);
            });
        }

        final void wrong(String what) {
            test.problem(what + ", when its size is " + size);
        }

        // ---- Places and blocks ----

        /** So many blocks at its usual size, as whole blocks for the size it has. */
        final int blocks(double usual) {
            return (int) Math.round(usual * size);
        }

        /** @param right less than 0 is to its left */
        final Location at(double right, double up, double ahead) {
            return place(-right, up, ahead);
        }

        final void fill(Box box, Block with) {
            for (int right = box.left; right <= box.right; right++) {
                for (int up = box.low; up <= box.high; up++) {
                    for (int ahead = box.near; ahead <= box.far; ahead++) test.lay(x - right, y + up, z + ahead, with.defaultBlockState());
                }
            }
        }

        final int count(Box box, Block of) {
            int count = 0;
            for (int right = box.left; right <= box.right; right++) {
                for (int up = box.low; up <= box.high; up++) {
                    for (int ahead = box.near; ahead <= box.far; ahead++) {
                        BlockState there = mode.land().state(x - right, y + up, z + ahead);
                        if (there != null && there.is(of)) count++;
                    }
                }
            }
            return count;
        }

        /** Some of that has to be gone afterwards. @param name what it is, for the report */
        final void hasToBreak(String name, Box box, Block of) {
            breaks.add(new Broken(name, box, of, count(box, of)));
        }
    }

    /** Walls all around them, which hold for one sweep. */
    static final class ClawSweep extends Duel {
        private static final double FAR = 5;

        ClawSweep() {
            super("claw_sweep", "Claw sweep: a wall stops it, and then that wall is gone");
        }

        @Override
        void builds(boolean knows) {
            if (!knows) return;
            int far = blocks(FAR);
            Box walls = new Box(-1, 1, 0, 2, far - 1, far + 1);
            fill(walls, Blocks.STONE);
            fill(new Box(0, 0, 0, 2, far, far), Blocks.AIR);
            hasToBreak("the wall in front of them", walls, Blocks.STONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, blocks(FAR));
        }
    }

    /** They run out from under its foot. */
    static final class Stomp extends Duel {
        private static final int RUNS = 8;

        Stomp() {
            super("stomp", "Stomp: whoever gets out from under it is not hit");
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, (knows ? 2 : 1) * size);
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (knows && now >= RUNS) who.at(who.at().add(0, 0, STEP));
        }
    }

    /** They stand on a pillar, with a roof over them or without. */
    static final class OverheadClaw extends Duel {
        /** So far away the pillar is, and so high. */
        private static final double FAR = 4, HIGH = 5;

        OverheadClaw() {
            super("overhead_claw", "Overhead claw: a roof stops it, and then that roof is gone");
        }

        @Override
        void builds(boolean knows) {
            int far = blocks(FAR), top = high();
            fill(new Box(0, 0, 0, top - 1, far, far), Blocks.STONE);
            if (!knows) return;
            Box roof = new Box(-1, 1, top + 2, top + 2, far - 1, far + 1);
            fill(roof, Blocks.STONE);
            hasToBreak("the roof over them", roof, Blocks.STONE);
        }

        private int high() {
            return (int) Math.ceil(HIGH * size);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, high(), blocks(FAR));
        }
    }

    /** They step aside when it goes still. */
    static final class Bite extends Duel {
        private static final int STEPS = 14;

        Bite() {
            super("bite", "Bite: whoever steps aside in time is not hit");
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, 6 * size);
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (knows && now >= STEPS) who.at(who.at().add(STEP, 0, 0));
        }
    }

    /** Something firm is between them and its tunnel. */
    static final class TunnelClaw extends Duel {
        TunnelClaw() {
            super("tunnel_claw", "Tunnel claw: it does not get around a corner", Stance.TUNNEL);
        }

        @Override
        void builds(boolean knows) {
            if (!knows) return;
            Box wall = new Box(-3, 3, 0, 3, blocks(5), blocks(6));
            fill(wall, Blocks.STONE);
            hasToBreak("what is in its way", wall, Blocks.STONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, blocks(9));
        }
    }

    /** They keep away from its jaws. */
    static final class TunnelBite extends Duel {
        TunnelBite() {
            super("tunnel_bite", "Tunnel bite: it only gets whoever is right in front of it", Stance.FLAT);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, blocks(knows ? 9 : 4));
        }
    }

    /** They are in a hole in the ground, with three blocks over them or with five. */
    static final class Slam extends Duel {
        private static final int THIN = 3, THICK = 5;
        private static final double FAR = 5;

        Slam() {
            super("ground_slam", "Ground slam: it goes through a thin roof, but not through a thick one");
        }

        private static int roof(boolean knows) {
            return knows ? THICK : THIN;
        }

        @Override
        void builds(boolean knows) {
            int roof = roof(knows), far = blocks(FAR);
            fill(new Box(-2, 2, -roof - 3, -1, far - 2, far + 2), Blocks.STONE);
            fill(new Box(0, 0, -roof - 2, -roof - 1, far, far), Blocks.AIR);
            if (!knows) hasToBreak("the roof over them", new Box(0, 0, -roof, -1, far, far), Blocks.STONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, -roof(knows) - 2, blocks(FAR));
        }
    }

    /** They are in a narrow tunnel, close to the opening or at the end of it. */
    static final class Arms extends Duel {
        /** Any closer than this there is no room for a wall between it and somebody, in blocks at its usual size, and in blocks however small it is. */
        private static final int CLOSE = 6, CLOSEST = 4;
        /** How far away the opening is, and the other end of the tunnel, in blocks. */
        private static final int OPENS = 4, ENDS = 15;

        Arms() {
            super("reaching_arm", "Reaching arm: it does not get to the end of a long hole");
        }

        @Override
        void builds(boolean knows) {
            fill(new Box(-2, 2, 0, 3, blocks(OPENS), ENDS + 1), Blocks.STONE);
            fill(new Box(0, 0, 0, 1, blocks(OPENS), ENDS), Blocks.AIR);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, blocks(knows ? 14 : 8));
        }

        /** Walls all around somebody stop it as well, however far away they are and however thin that is. */
        @Override
        void after(StandIn who, boolean knows) {
            if (knows) return;
            for (int far = Math.max(CLOSEST, blocks(CLOSE)); far <= Arm.REACH * size; far++) {
                fill(new Box(-2, 2, 0, 3, blocks(OPENS) - 1, ENDS + 1), Blocks.AIR);
                fill(new Box(-2, 2, 0, 3, far - 2, far + 2), Blocks.STONE);
                fill(new Box(-1, 1, 0, 2, far - 1, far + 1), Blocks.AIR);
                for (double off = -1; off <= 1; off += 0.5) {
                    if (Arm.gets(mode.giant(), mode.giant().at(), at(0, 0, far + off))) wrong("it goes right through a thin wall that is " + (far - 2) + " blocks away");
                }
            }
        }
    }

    /** A window right next to them or further away, and a torch. */
    static final class Glass extends Duel {
        Glass() {
            super("howl", "Howl: all glass breaks, and the lights go out");
        }

        private static Box window(boolean knows) {
            return new Box(knows ? 9 : 1, knows ? 9 : 1, 0, 2, 9, 11);
        }

        @Override
        void builds(boolean knows) {
            fill(window(knows), Blocks.GLASS);
            fill(new Box(-2, -2, 0, 0, 10, 10), Blocks.TORCH);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, 10);
        }

        @Override
        void after(StandIn who, boolean knows) {
            if (count(window(knows), Blocks.GLASS) > 0) wrong("there is still glass left");
            BlockData torch = who.sees.get(Position.block(x + 2, y, z + 10));
            if (torch == null || torch.getLightEmission() > 0) wrong("the lights do not go out");
        }
    }

    /** They stand on a platform high up, and jump down when it rips out the ground. */
    static final class Thrown extends Duel {
        private static final Box PLATFORM = new Box(-2, 2, 20, 20, 12, 16);
        /** They run from this tick on, for so long. */
        private static final int RUNS = 18, STOPS = RUNS + SECOND;

        Thrown() {
            super("thrown_ground", "Thrown ground: whoever leaves the platform is not hit");
        }

        @Override
        void builds(boolean knows) {
            fill(PLATFORM, Blocks.OAK_PLANKS);
            if (!knows) hasToBreak("the platform", PLATFORM, Blocks.OAK_PLANKS);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 21, knows ? 16 : 14);
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (!knows) return;
            if (now >= RUNS && now < STOPS) who.at(who.at().add(0, 0, STEP));
            falls(who);
        }
    }

    /** They hear it scratch over their heads, and run. */
    static final class Ceiling extends Duel {
        private static final Box ROOF = new Box(-4, 4, 5, 5, 4, 12);
        private static final int RUNS = 10, FAR = 15;

        Ceiling() {
            super("ceiling_drop", "Ceiling drop: whoever hears it scratch can get away");
        }

        @Override
        List<StandIn> cast() {
            List<StandIn> cast = super.cast();
            // It counts as a teleport, and here it does that again and again
            off(BloodSetting.TELEPORT_PAUSE, BloodSetting.TELEPORT_SAME, BloodSetting.TELEPORT_GRIP_1, BloodSetting.TELEPORT_GRIP_2, BloodSetting.TELEPORT_GRIP_3);
            return cast;
        }

        @Override
        void builds(boolean knows) {
            fill(ROOF, Blocks.STONE);
            hasToBreak("the ceiling", ROOF, Blocks.STONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, 8);
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (knows && now >= RUNS) who.at(at(Math.min(FAR, (now - RUNS) * STEP), 0, 8));
        }

        @Override
        void after(StandIn who, boolean knows) {
            if (!heard(who, Text.SCRATCHES)) wrong("they cannot hear it scratch at the ceiling");
        }
    }

    /** They run to one side until it no longer turns, and then to the other one. */
    static final class RunOver extends Duel {
        /** So long the lane it runs along is, so far that goes to each side, and so high up nothing is in the way, in blocks. */
        private static final int LONG = 34, SIDE = 9, HIGH = 14;
        /** It takes them so many ticks to see that, and they stay on the lane. */
        private static final int REACTS = 6;
        private static final double MOST = 7;
        private Matador matador;

        RunOver() {
            super(Charge.ID, "Charge: whoever turns around when its jaws snap is not run over");
        }

        @Override
        void builds(boolean knows) {
            matador = new Matador(() -> REACTS);
            fill(new Box(-SIDE, SIDE, -1, -1, 0, LONG), Blocks.STONE);
            fill(new Box(-SIDE, SIDE, 0, HIGH, 0, LONG), Blocks.AIR);
        }

        /** As close as somebody can be to it when it begins with that. */
        private double far() {
            return Charge.FROM * mode.giant().speed() + 1;
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, far());
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (!knows) return;
            Location next = who.at().add(matador.way(who.at()).multiply(STEP));
            if (Math.abs(next.getX() - home.getX()) <= MOST && next.getZ() > home.getZ()) who.at(next);
        }
    }

    /** They run when it scratches under their feet. */
    static final class Hand extends Duel {
        private static final int RUNS = 8;
        private static final Box GROUND = new Box(-2, 2, -3, -1, 6, 10);

        Hand() {
            super(BuriedHand.ID, "Buried hand: whoever runs when it scratches under them is not hit");
        }

        @Override
        void builds(boolean knows) {
            fill(GROUND, Blocks.STONE);
            hasToBreak("the ground it comes out of", GROUND, Blocks.STONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, 0, 8);
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            if (knows && now >= RUNS) who.at(who.at().add(0, 0, STEP));
        }

        @Override
        void after(StandIn who, boolean knows) {
            if (!heard(who, Text.SCRATCHES)) wrong("they cannot hear it scratch under the ground");
        }
    }

    /** They stand on a tower that is one block wide. */
    static final class ThinTower extends Duel {
        private static final int HIGH = 24;

        ThinTower() {
            super("falling_tower", "Falling tower: nothing is left of it");
        }

        @Override
        boolean hurts() {
            return false;
        }

        private Box tower() {
            return new Box(0, 0, 0, HIGH - 1, blocks(5), blocks(5));
        }

        @Override
        void builds(boolean knows) {
            fill(tower(), Blocks.COBBLESTONE);
        }

        @Override
        Location stands(boolean knows) {
            return at(0, HIGH, blocks(5));
        }

        @Override
        void acts(StandIn who, boolean knows, int now) {
            falls(who);
        }

        @Override
        void after(StandIn who, boolean knows) {
            int left = count(tower(), Blocks.COBBLESTONE);
            if (left > 0) wrong(left + " blocks of it are still there");
        }

        /** There is nothing anybody could do about it. */
        @Override
        void plays(Script script, double size) {
            round(script, careless, false, size);
            script.during(3 * SECOND, () -> falls(careless)).expect("whoever stood on it is still up there", () -> careless.at().getY() < y + 1);
        }
    }
}
