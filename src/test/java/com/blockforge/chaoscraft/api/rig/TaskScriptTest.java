package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static com.blockforge.chaoscraft.api.rig.DodgeSpec.Move.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Each ready-made job can be done in time, and ignoring it or running away gets you. */
class TaskScriptTest {

    private static void keepsItsPromises(DodgeSpec.Move move, Supplier<DodgeScript> script) {
        DodgeSpec spec = DodgeSpec.of("job", "Job", DodgeSpec.Kind.BLOCK, 2, Set.of(move), false, "Do the job.",
                40, 60, 15, script);
        assertEquals(List.of(), Checks.check(spec, Checks.QUICK, Checks.Lists.none()));
    }

    /** A job with one block to look at. */
    private abstract static class Job extends TaskScript {
        private Bone marker;

        @Override
        protected void make() {
            marker = bone().add(Part.box("stone", 0, 4, 0, 1, 1, 1).ghost());
            jobs();
        }

        abstract void jobs();

        @Override
        protected int window() {
            return 240;
        }

        @Override
        protected String task() {
            return "Do the job";
        }

        @Override
        protected void look(int t, Frame f) {
            f.bone(marker);
        }
    }

    private static class Smash extends Job {
        final Tasks.WeakPoints weak = new Tasks.WeakPoints();

        @Override
        void jobs() {
            for (int i = 0; i < 3; i++) {
                float[] at = around(i, 3, 6, 0.3f);
                weak.add("weak" + i, at[0], 1.2f, at[1], 0.6f, 3);
            }
        }

        @Override
        protected void look(int t, Frame f) {
            if (!succeeded()) weak.declare(f);
        }

        @Override
        public void onStrike(String id, Actor by) {
            weak.strike(id, now);
        }

        @Override
        protected boolean done() {
            return weak.allBroken();
        }

        @Override
        public Coach coach(int t, Actor me) {
            return weak.coach(me, "Break them");
        }
    }

    private static class InOrder extends Smash {
        @Override
        public void onStrike(String id, Actor by) {
            weak.strikeInOrder(id, now);
        }
    }

    private static class Gather extends Job {
        private final Tasks.Pickups shards = new Tasks.Pickups();

        @Override
        void jobs() {
            for (int i = 0; i < 4; i++) {
                float[] at = around(i, 4, 7, 0.5f);
                shards.add(at[0], at[1]);
            }
        }

        @Override
        protected void work(int t, Frame f) {
            shards.take(stage.actors);
        }

        @Override
        protected boolean done() {
            return shards.all();
        }

        @Override
        public Coach coach(int t, Actor me) {
            return shards.coach(me, "Gather them");
        }
    }

    private static class Bring extends Job {
        private Tasks.Carry bomb;

        @Override
        void jobs() {
            bomb = new Tasks.Carry(6, 0, -6, 0);
        }

        @Override
        protected void work(int t, Frame f) {
            bomb.update(stage.actors);
        }

        @Override
        protected boolean done() {
            return bomb.delivered();
        }

        @Override
        public Coach coach(int t, Actor me) {
            return bomb.coach(me, "Pick it up", "Take it to the well");
        }
    }

    private static class Hold extends Job {
        private Tasks.Charge circle;

        @Override
        void jobs() {
            circle = new Tasks.Charge(0, 7, 2, 80);
        }

        @Override
        protected void work(int t, Frame f) {
            circle.update(stage.actors);
        }

        @Override
        protected boolean done() {
            return circle.full();
        }

        @Override
        public Coach coach(int t, Actor me) {
            return circle.coach("Stand in the circle");
        }
    }

    private static class SendBack extends Job {
        private Tasks.Volley charge;

        @Override
        void jobs() {
            charge = new Tasks.Volley(0, 4, 12, 3, 3, stage.warn(), 60, 20);
        }

        @Override
        protected int window() {
            return 320;
        }

        @Override
        protected void work(int t, Frame f) {
            charge.update(f, t);
        }

        @Override
        public void onStrike(String id, Actor by) {
            if (id.equals(Tasks.Volley.ID)) charge.strike(now);
        }

        @Override
        protected boolean done() {
            return charge.returned() >= 2;
        }

        @Override
        public Coach coach(int t, Actor me) {
            return charge.coach(me, t, "Punch it back");
        }
    }

    @Test
    void breakingWeakPoints() {
        keepsItsPromises(STRIKE, Smash::new);
    }

    @Test
    void hittingThemInOrder() {
        keepsItsPromises(ORDER, InOrder::new);
    }

    @Test
    void gathering() {
        keepsItsPromises(GATHER, Gather::new);
    }

    @Test
    void carrying() {
        keepsItsPromises(CARRY, Bring::new);
    }

    @Test
    void holdingASpot() {
        keepsItsPromises(HOLD, Hold::new);
    }

    @Test
    void punchingAShotBack() {
        keepsItsPromises(REFLECT, SendBack::new);
    }
}
