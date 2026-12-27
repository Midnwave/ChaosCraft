package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You are being put under, and told to count backwards. Posts carry one skull to a handful: strike
 * them from the most to the fewest. They trade places after every one, and a miscount starts you over.
 */
final class CountBackwards extends Vigil {
    private static final float RIM = 5.6f;
    private static final int SLIDE = 16;

    private Bone[] posts, caps, skulls;
    private Bone needle, table;
    private int numbers, gas, beats, next;
    private boolean shuffles;
    private float turn;
    private int[] seat, before;
    private int slid = -1000;
    private final List<Actor> wrong = new ArrayList<>();
    private float[] jab;
    private int jabTick = -100;

    @Override
    protected void make() {
        numbers = Math.min(6, count("numbers") + (fear().worst() >= 3 ? 1 : 0));
        gas = timed(stage.option("gas-ticks"), 36);
        shuffles = stage.option("shuffle") >= 0.5f;
        turn = roll(0, TAU);
        next = numbers;
        seat = new int[numbers];
        before = new int[numbers];
        for (int i = 0; i < numbers; i++) seat[i] = i;
        shuffle();
        System.arraycopy(seat, 0, before, 0, numbers);

        posts = bones(numbers);
        caps = bones(numbers);
        skulls = bones(numbers);
        for (int i = 0; i < numbers; i++) {
            Decor.post(posts[i], "stripped_pale_oak_log", "white_wool", 1.0f);
            box(caps[i], "sea_lantern", 0, 0, 0, 0.66f, 0.12f, 0.66f);
            for (int k = 0; k <= i; k++) Decor.skull(skulls[i], 0, k * 0.56f, 0, 0.55f);
        }
        needle = bone();
        box(needle, "iron_block", 0, 1.1f, 0, 0.12f, 2.2f, 0.12f);
        box(needle, "glass", 0, 3.1f, 0, 0.8f, 1.8f, 0.8f);
        box(needle, "lime_stained_glass", 0, 2.8f, 0, 0.6f, 1.1f, 0.6f);
        box(needle, "iron_block", 0, 4.1f, 0, 1.3f, 0.16f, 0.4f);
        box(needle, "iron_block", 0, 4.6f, 0, 0.16f, 0.9f, 0.16f);
        box(needle, "iron_block", 0, 5.1f, 0, 0.9f, 0.16f, 0.4f);
        table = bone();
        box(table, "iron_block", 0, 0.05f, 0, 1.4f, 0.08f, 2.8f);
        box(table, "white_wool", 0, 0.12f, 0, 1.2f, 0.08f, 2.6f);
    }

    private void shuffle() {
        for (int i = numbers - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = seat[i];
            seat[i] = seat[j];
            seat[j] = swap;
        }
    }

    @Override
    protected int window() {
        return numbers * 62 + 220;
    }

    @Override
    protected String task() {
        return "Count backwards: most skulls first";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** Where the post with {@code i + 1} skulls stands. */
    private float[] place(int i) {
        return polar(turn + TAU * seat[i] / numbers, RIM);
    }

    private boolean sliding(int t) {
        return t < slid + SLIDE;
    }

    @Override
    protected void work(int t, Frame f) {
        for (Actor actor : wrong) {
            fear().frighten(f, actor);
            f.notice("Miscounted. Start again", 0xFF3030);
            f.sound("block.note_block.didgeridoo", 0, 1, 0, 3f, 0.5f);
        }
        wrong.clear();
        if (t < stage.warn()) return;
        if (!sliding(t)) {
            for (int i = 0; i < next; i++) {
                float[] at = place(i);
                f.target("n" + i, at[0], 1.6f, at[1], 0.8f);
            }
        }
        if (t >= stage.warn() - lead() && t + lead() + 8 < deadline() && (t - stage.warn() + lead()) % gas == 0) {
            if (beats++ % 2 == 0) {
                for (int k = 0; k < 28; k++) {
                    threats.addUnmarked(new Hit.Ring(0, 0, 0.5f + k * 0.4f, 0.5f, 0, ANKLE), t + lead() + k, 1);
                }
                f.warn(new Hit.Circle(0, 0, 0.8f, 0, 1), 0x60FF60);
            } else {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.3f * big(), 0, 2.6f), t + lead(), 5);
                    if (actor == stage.target) {
                        jab = new float[]{actor.pos.x, actor.pos.z};
                        jabTick = t + lead();
                    }
                }
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (next <= 0 || sliding(now)) return;
        if (!id.equals("n" + (next - 1))) {
            next = numbers;
            if (!wrong.contains(by)) wrong.add(by);
        } else {
            next--;
        }
        slid = now;
        System.arraycopy(seat, 0, before, 0, numbers);
        if (shuffles && next > 1) shuffle();
    }

    @Override
    protected boolean done() {
        return next <= 0;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        put(f, table, 0, -0.2f * (1 - rise), 0).rotY(turn);
        float slide = smooth((t - slid) / (float) SLIDE);
        for (int i = 0; i < numbers; i++) {
            float from = turn + TAU * before[i] / numbers;
            float to = turn + TAU * seat[i] / numbers;
            float angle = from + wrap(to - from) * slide;
            float x = sin(angle) * RIM;
            float z = cos(angle) * RIM;
            float sunk = -4.5f * (1 - rise);
            boolean counted = i >= next || succeeded();
            put(f, posts[i], x, sunk, z).rotY(angle);
            put(f, caps[i], x, sunk + 1.3f, z).rotY(angle);
            if (!counted) hide(f, caps[i]);
            Frame.State stack = put(f, skulls[i], x, sunk + 1.55f, z).rotY(angle);
            if (counted) stack.hide();
        }
        int since = t - jabTick;
        if (jab == null || succeeded() || since < -lead() || since > 10) {
            hide(f, needle);
        } else {
            put(f, needle, jab[0], since < -6 ? 3.2f : since < 0 ? -since * 0.53f : 0, jab[1]);
            if (since == 0) {
                f.sound("item.trident.hit_ground", jab[0], 0, jab[1], 3f, 1.4f);
                f.particle("ITEM_SLIME", jab[0], 0.3f, jab[1], 16, 0.5f);
            }
        }
        if (!playing(t)) return;
        for (Hit hit : threats.at(t)) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            if (ring.radius() < 0.6f) f.sound("block.fire.extinguish", 0, 0.5f, 0, 3f, 0.5f);
            int dots = Math.min(60, Math.round(ring.radius() * 7) + 6);
            for (int i = 0; i < dots; i++) {
                float a = TAU * i / dots;
                f.dust(0x70E060, sin(a) * ring.radius(), 0.25f, cos(a) * ring.radius(), 1, 0.08f, 1.5f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || next <= 0 || sliding(t)) return Coach.NONE;
        float[] at = place(next - 1);
        return punch(me, at[0], at[1], "n" + (next - 1), "Punch the tallest stack left");
    }
}
