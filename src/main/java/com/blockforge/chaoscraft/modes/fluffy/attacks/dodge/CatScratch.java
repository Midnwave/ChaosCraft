package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A three-clawed paw rakes the floor through wherever you stand, from a new side every time: stand between
 * two claws. The last swipe brings a second paw across the first one.
 */
public class CatScratch extends ZoneScript {
    private static final float YARD = 8.5f;
    private static final float BACK = 9;
    private static final float REACH = 16;
    private static final float TAIL = 3.5f;
    private static final int READY = 26;

    private record Rake(int start, int slot, float[] from, float[] dir) {}

    private final List<Rake> rakes = new ArrayList<>();
    private Bone[] paws;
    private Bone[][] gashes;
    private Bone fence;
    private int[] at;
    private boolean cross;
    private float spacing, angle;

    @Override
    protected void build() {
        int swipes = Math.round(stage.option("swipes"));
        cross = stage.option("cross") >= 1;
        spacing = 2.3f * stage.size();
        at = new int[swipes];
        for (int i = 0; i < swipes; i++) at[i] = stage.warn() + i * period();
        paws = new Bone[2];
        gashes = new Bone[2][3];
        for (int p = 0; p < 2; p++) {
            paws[p] = bone();
            hand(paws[p], p == 0 ? "orange_wool" : "gray_wool");
            for (int c = 0; c < 3; c++) {
                gashes[p][c] = bone().add(FluffyShapes.box("red_stained_glass", 0, 0, 0.5f, 0.45f, 0.08f, 1));
            }
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
        angle = (float) (stage.random.nextDouble() * Math.PI * 2);
    }

    /** A paw with three great hooked claws, one for each gash. */
    private void hand(Bone b, String fur) {
        float s = stage.size();
        b.add(FluffyShapes.box(fur, 0, 2.2f * s, -2.3f * s, 5.6f * s, 1.5f * s, 1.8f * s));
        b.add(FluffyShapes.box("white_wool", 0, 2.6f * s, -3.6f * s, 4.2f * s, 1.3f * s, 1.4f * s));
        for (int c = -1; c <= 1; c++) {
            float x = c * spacing;
            b.add(FluffyShapes.box(fur, x, 1.9f * s, -1.0f * s, 1.3f * s, 1.3f * s, 1.5f * s).rotX(0.35));
            b.add(FluffyShapes.box("white_wool", x, 1.3f * s, -0.2f * s, 1.1f * s, 0.9f * s, 0.9f * s).rotX(0.35));
            b.add(FluffyShapes.box("pink_concrete", x, 0.82f * s, -0.25f * s, 0.6f * s, 0.14f * s, 0.6f * s));
            b.add(FluffyShapes.box("quartz_block", x, 0.85f * s, 0.25f * s, 0.34f * s, 0.34f * s, 0.8f * s).rotX(0.9));
            b.add(FluffyShapes.box("quartz_block", x, 0.25f * s, 0.46f * s, 0.24f * s, 0.7f * s, 0.24f * s).rotX(-0.2));
        }
    }

    private int period() {
        return READY + sweepTicks() + Math.max(6, Math.round(12 / stage.speed()));
    }

    private float pace() {
        return 0.72f * stage.speed();
    }

    private int sweepTicks() {
        return (int) Math.ceil((REACH + TAIL) / pace());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return at[at.length - 1] + READY + sweepTicks() + 14;
    }

    /** The piece of one claw's path that is cutting at tick t, or null. */
    private Hit.Lane claw(Rake rake, int c, int t) {
        float gone = (t - rake.start()) * pace();
        if (gone < 0 || gone > REACH + TAIL) return null;
        float head = Math.min(REACH, gone), tail = Math.max(0, gone - TAIL);
        if (tail >= head) return null;
        float x = rake.from()[0] + rake.dir()[1] * c * spacing;
        float z = rake.from()[1] - rake.dir()[0] * c * spacing;
        return new Hit.Lane(x + rake.dir()[0] * tail, z + rake.dir()[1] * tail, x + rake.dir()[0] * head,
                z + rake.dir()[1] * head, 0.6f * stage.size(), 0, 2.4f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Rake rake : rakes) {
            for (int c = -1; c <= 1; c++) {
                Hit.Lane lane = claw(rake, c, t);
                if (lane != null) hits.add(lane);
            }
        }
        return hits;
    }

    private void aim(int i, int t) {
        angle += (stage.random.nextBoolean() ? 1 : -1) * (1.0f + stage.random.nextFloat() * 1.3f);
        boolean two = cross && i == at.length - 1;
        for (int p = 0; p < (two ? 2 : 1); p++) {
            double a = angle + p * Math.PI / 2;
            float[] dir = {sin(a), cos(a)};
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            float out = (float) Math.hypot(px, pz);
            if (out > YARD - 0.5f) {
                px *= (YARD - 0.5f) / out;
                pz *= (YARD - 0.5f) / out;
            }
            rakes.add(new Rake(t + READY, p, new float[]{px - dir[0] * BACK, pz - dir[1] * BACK}, dir));
        }
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < at.length; i++) {
            if (t == at[i]) {
                aim(i, t);
                f.sound("entity.cat.hiss", stage.target.pos.x, 2, stage.target.pos.z, 2.5f, 0.6f);
                if (cross && i == at.length - 1) f.notice("Double swipe!", 0xFF66AA);
            }
        }
        Rake[] live = new Rake[2];
        for (Rake rake : rakes) {
            if (t >= rake.start() - READY && t <= rake.start() + sweepTicks() + 8) live[rake.slot()] = rake;
        }
        for (int p = 0; p < 2; p++) {
            Rake rake = live[p];
            Frame.State paw = f.bone(paws[p]);
            for (int c = 0; c < 3; c++) f.bone(gashes[p][c]).hide();
            if (rake == null) {
                paw.hide();
                continue;
            }
            float heading = (float) Math.atan2(rake.dir()[0], rake.dir()[1]);
            float gone = (t - rake.start()) * pace();
            float along = Math.max(0, Math.min(REACH, gone));
            float lift = t < rake.start() ? 2.6f * smooth((rake.start() - t) / 8f) : gone > REACH ? 3 : 0;
            paw.at(rake.from()[0] + rake.dir()[0] * along, lift, rake.from()[1] + rake.dir()[1] * along)
                    .rotY(heading).scale(smooth((t - (rake.start() - READY)) / 7f));
            if (gone > REACH + TAIL + 3) paw.hide();
            for (int c = -1; c <= 1; c++) {
                float x = rake.from()[0] + rake.dir()[1] * c * spacing;
                float z = rake.from()[1] - rake.dir()[0] * c * spacing;
                if (along > 0.1f) {
                    Frame.State gash = f.bone(gashes[p][c + 1]);
                    gash.visible = true;
                    gash.at(x, 0.1f, z).rotY(heading).scale(1, 1, along);
                }
                if (t < rake.start()) {
                    f.warn(new Hit.Lane(x, z, x + rake.dir()[0] * REACH, z + rake.dir()[1] * REACH,
                            0.6f * stage.size(), 0, 2.4f), 0xFF3355);
                }
                Hit.Lane cut = claw(rake, c, t);
                if (cut != null && t % 2 == 0) f.particle("SWEEP_ATTACK", cut.x2(), 0.6f, cut.z2(), 1, 0);
            }
            if (t == rake.start()) {
                f.sound("item.trident.riptide_1", rake.from()[0], 1, rake.from()[1], 2f, 1.6f);
                f.sound("entity.player.attack.sweep", stage.target.pos.x, 1, stage.target.pos.z, 2f, 0.6f);
            }
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
