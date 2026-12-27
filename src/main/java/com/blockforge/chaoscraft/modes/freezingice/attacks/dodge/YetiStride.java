package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Something invisible and very heavy is walking after you. Only its footprints show: step out from
 * under each foot, then hop the ring of snow the stamp throws out. It takes longer strides as it goes.
 */
public class YetiStride extends ZoneScript {
    private static final float YARD = 10;

    private float[][] steps;
    private float walkerX, walkerZ, walkerYaw;
    private Bone foot, rim;
    private Bone[] prints;

    @Override
    protected void build() {
        steps = new float[Math.round(stage.option("steps"))][];
        double a = stage.random.nextDouble() * Math.PI * 2;
        walkerX = sin(a) * (YARD - 1);
        walkerZ = cos(a) * (YARD - 1);
        walkerYaw = heading(-walkerX, -walkerZ);

        foot = bone();
        box(foot, "white_wool", 0, 1.0f, -0.3f, 2.2f, 1.6f, 2.4f);
        box(foot, "snow_block", 0, 0.45f, 0.3f, 2.6f, 0.9f, 2.8f);
        for (int toe = -1; toe <= 1; toe++) {
            box(foot, "white_wool", toe * 0.85f, 0.45f, 1.95f, 0.75f, 0.8f, 0.8f);
            box(foot, "black_concrete", toe * 0.85f, 0.3f, 2.45f, 0.3f, 0.35f, 0.35f);
        }
        box(foot, "white_wool", 0, 3.4f, -0.5f, 1.7f, 3.4f, 1.7f);
        box(foot, "light_blue_wool", 0, 6.2f, -0.6f, 2.0f, 2.4f, 2.0f);
        for (int k = 0; k < 6; k++) {
            icicle(foot, (k % 3 - 1) * 0.8f, 2.1f + k * 0.5f, -1.5f + (k / 3) * 2.0f, 0.8f, 0.22f);
        }
        prints = new Bone[steps.length];
        for (int i = 0; i < steps.length; i++) {
            Bone print = prints[i] = bone();
            box(print, "light_blue_concrete", 0, 0.03f, -0.2f, 1.9f, 0.04f, 2.2f);
            for (int toe = -1; toe <= 1; toe++) box(print, "light_blue_concrete", toe * 0.75f, 0.035f, 1.35f, 0.6f, 0.04f, 0.65f);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private int interval() {
        return Math.max(32, Math.round(40 / stage.speed()));
    }

    private int stampAt(int i) {
        return stage.warn() + lead() + i * interval();
    }

    @Override
    protected int lead() {
        return 24;
    }

    @Override
    public int duration() {
        return stampAt(steps.length - 1) + 40;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float ringAt(int since) {
        return 2.2f + (since - 3) * 0.36f;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < steps.length; i++) {
            if (steps[i] == null) continue;
            int since = t - stampAt(i);
            if (since >= 0 && since < 3) hits.add(new Hit.Circle(steps[i][0], steps[i][1], 2.1f, 0, 3));
            if (since >= 3 && ringAt(since) < 7.5f) {
                hits.add(new Hit.Ring(steps[i][0], steps[i][1], ringAt(since), 0.45f, 0, 0.55f));
            }
        }
        return hits;
    }

    /** The next footfall: a stride from the last one toward the player, left then right. */
    private void stride(int i) {
        Actor prey = stage.actors.get((i / 3) % stage.actors.size());
        float dx = prey.pos.x - walkerX, dz = prey.pos.z - walkerZ;
        float d = length(dx, dz);
        float reach = Math.min(d, 3.6f + i * 0.2f);
        walkerYaw = heading(dx, dz);
        float side = i % 2 == 0 ? 1 : -1;
        float x = walkerX + (d < 0.1f ? 0 : dx / d * reach), z = walkerZ + (d < 0.1f ? 0 : dz / d * reach);
        walkerX = x;
        walkerZ = z;
        steps[i] = new float[]{x + cos(walkerYaw) * side * 0.8f, z - sin(walkerYaw) * side * 0.8f, walkerYaw};
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 18f)), 0);
        int next = -1;
        for (int i = 0; i < steps.length; i++) {
            if (t == stampAt(i) - lead()) {
                stride(i);
                replan();
                f.sound("entity.warden.nearby_closer", steps[i][0], 2, steps[i][1], 3f, 0.6f);
            }
            if (steps[i] != null && t >= stampAt(i) - lead() && t < stampAt(i) + 12) next = i;
            Frame.State print = f.bone(prints[i]);
            if (steps[i] == null || t < stampAt(i) || t > stampAt(i) + 90) {
                print.hide();
                continue;
            }
            print.at(steps[i][0], -0.06f * clamp01((t - stampAt(i) - 60) / 30f), steps[i][1]).rotY(steps[i][2]);
            int since = t - stampAt(i);
            if (since == 0) {
                thud(f, steps[i][0], steps[i][1]);
                f.sound("entity.ravager.step", steps[i][0], 0.5f, steps[i][1], 4f, 0.5f);
                chill(f, 2, steps[i][0], steps[i][1], 3);
            }
            if (since >= 3 && ringAt(since) < 7.5f) {
                float r = ringAt(since);
                for (int k = 0; k < 26; k++) {
                    double angle = Math.PI * 2 * k / 26;
                    f.dust(0xFFFFFF, steps[i][0] + sin(angle) * r, 0.25f, steps[i][1] + cos(angle) * r, 2, 0.12f, 1.6f);
                }
            }
        }
        Frame.State leg = f.bone(foot);
        if (next < 0) {
            leg.hide();
            return;
        }
        int since = t - stampAt(next);
        // The foot fades in from above only as it comes down
        float fall = clamp01((since + 9) / 9f);
        float lift = since < 3 ? 9 * (1 - fall * fall) : 9 * smooth((since - 3) / 9f);
        if (since < -9) leg.hide();
        else leg.at(steps[next][0], lift, steps[next][1]).rotY(steps[next][2]);
        if (since < 0 && t % 3 == 0) {
            for (int k = 0; k < 14; k++) {
                double angle = Math.PI * 2 * k / 14;
                f.dust(0x66CCFF, steps[next][0] + sin(angle) * 2.1f, 0.15f, steps[next][1] + cos(angle) * 2.1f, 1, 0.1f, 1.4f);
            }
        }
    }
}
