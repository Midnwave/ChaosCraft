package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Cursed presents drop around you. Each one bursts along the arms of its ribbon: straight (+) or
 * diagonal (X). Find the patch of floor that no ribbon points to.
 */
public class FrostGifts extends ZoneScript {
    private static final float YARD = 9, REACH = 24;

    private static final class Gift {
        float x, z, yaw;
        boolean diagonal;
    }

    private Gift[][] rounds;
    private Bone[] plus, cross;
    private Bone[] rays;
    private Bone rim;

    @Override
    protected void build() {
        rounds = new Gift[Math.round(stage.option("rounds"))][];
        int count = Math.round(stage.option("gifts"));
        for (int r = 0; r < rounds.length; r++) {
            rounds[r] = new Gift[count + (r + 1) / 2];
            for (int i = 0; i < rounds[r].length; i++) {
                Gift gift = rounds[r][i] = new Gift();
                for (int tries = 0; tries < 30; tries++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float d = 1.5f + stage.random.nextFloat() * (YARD - 2.5f);
                    gift.x = sin(a) * d;
                    gift.z = cos(a) * d;
                    boolean apart = true;
                    for (int k = 0; k < i; k++) apart &= length(gift.x - rounds[r][k].x, gift.z - rounds[r][k].z) > 3;
                    if (apart) break;
                }
                gift.diagonal = stage.random.nextBoolean();
            }
        }
        int most = rounds[rounds.length - 1].length;
        String[] paper = {"red_wool", "lime_wool", "purple_wool", "blue_wool"};
        plus = new Bone[most];
        cross = new Bone[most];
        rays = new Bone[most];
        for (int i = 0; i < most; i++) {
            for (int kind = 0; kind < 2; kind++) {
                Bone box = bone();
                if (kind == 0) plus[i] = box;
                else cross[i] = box;
                String wrap = paper[(i + kind) % paper.length];
                box(box, wrap, 0, 0.55f, 0, 1.1f, 1.1f, 1.1f);
                box(box, wrap, 0, 1.18f, 0, 1.25f, 0.18f, 1.25f);
                // The ribbon across the lid points where the blast will go
                for (int arm = 0; arm < 2; arm++) {
                    double turn = arm * Math.PI / 2 + kind * Math.PI / 4;
                    box(box, "gold_block", 0, 1.3f, 0, 0.22f, 0.08f, 2.1f).rotY(turn);
                    for (int end = -1; end <= 1; end += 2) {
                        box(box, "gold_block", sin(turn) * end * 1.05f, 1.3f, cos(turn) * end * 1.05f, 0.4f, 0.1f, 0.4f)
                                .rotY(turn + Math.PI / 4);
                    }
                }
                box(box, "raw_gold_block", 0, 1.48f, 0, 0.4f, 0.28f, 0.4f).rotY(Math.PI / 4);
            }
            rays[i] = bone();
            for (int arm = 0; arm < 2; arm++) {
                box(rays[i], "light_blue_stained_glass", 0, 0.5f, 0, 1.0f, 0.7f, REACH).rotY(arm * Math.PI / 2);
                box(rays[i], "sea_lantern", 0, 0.5f, 0, 0.2f, 0.25f, REACH).rotY(arm * Math.PI / 2);
            }
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private int fuse() {
        return Math.max(46, Math.round(60 / stage.speed()));
    }

    private int landAt(int r) {
        return stage.warn() + r * (fuse() + 22);
    }

    private int burstAt(int r) {
        return landAt(r) + fuse();
    }

    @Override
    protected int lead() {
        return 40;
    }

    @Override
    public int duration() {
        return burstAt(rounds.length - 1) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** One present of each delivery lands with a ribbon pointing straight at somebody. */
    private void aim(int r) {
        Actor prey = stage.actors.get(r % stage.actors.size());
        Gift gift = rounds[r][0];
        double turn = gift.diagonal ? Math.PI / 4 : 0;
        float best = -Float.MAX_VALUE, dx = 0, dz = 1;
        for (int arm = 0; arm < 4; arm++) {
            float x = sin(arm * Math.PI / 2 + turn), z = cos(arm * Math.PI / 2 + turn);
            float inward = -(x * prey.pos.x + z * prey.pos.z);
            if (inward > best) {
                best = inward;
                dx = x;
                dz = z;
            }
        }
        float away = 2.5f + stage.random.nextFloat() * 1.5f;
        gift.x = prey.pos.x + dx * away;
        gift.z = prey.pos.z + dz * away;
        for (int i = 1; i < rounds[r].length; i++) {
            Gift other = rounds[r][i];
            if (length(gift.x - other.x, gift.z - other.z) < 2) {
                other.x = -other.x;
                other.z = -other.z;
            }
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < rounds.length; r++) {
            if (t < burstAt(r) || t >= burstAt(r) + 3) continue;
            for (Gift gift : rounds[r]) {
                for (int arm = 0; arm < 2; arm++) {
                    double a = arm * Math.PI / 2 + (gift.diagonal ? Math.PI / 4 : 0);
                    hits.add(new Hit.Lane(gift.x - sin(a) * REACH / 2, gift.z - cos(a) * REACH / 2,
                            gift.x + sin(a) * REACH / 2, gift.z + cos(a) * REACH / 2, 1.0f, 0, 3));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 18f)), 0);
        int now = -1;
        for (int r = 0; r < rounds.length; r++) {
            if (t == Math.max(2, landAt(r) - 16)) aim(r);
            if (t >= landAt(r) - 16 && t < burstAt(r) + 6) now = r;
        }
        for (int i = 0; i < plus.length; i++) {
            Frame.State straight = f.bone(plus[i]), slanted = f.bone(cross[i]), ray = f.bone(rays[i]);
            straight.hide();
            slanted.hide();
            ray.hide();
            if (now < 0 || i >= rounds[now].length) continue;
            Gift gift = rounds[now][i];
            float yaw = gift.diagonal ? (float) Math.PI / 4 : 0;
            if (t >= burstAt(now)) {
                ray.visible = true;
                ray.at(gift.x, 0, gift.z).rotY(yaw).scale(1, 1.2f - (t - burstAt(now)) * 0.15f, 1);
            } else {
                Frame.State box = gift.diagonal ? slanted : straight;
                box.visible = true;
                float fall = clamp01((t - landAt(now) + 16) / 16f);
                float left = (burstAt(now) - t) / (float) fuse();
                float shake = left < 0.35f ? sin(t * 2.4) * 0.07f : 0;
                box.at(gift.x + shake, 10 * (1 - fall * fall), gift.z).scale(1 + Math.max(0, 0.35f - left) * 0.5f);
            }
            if (t == landAt(now)) {
                f.sound("block.wool.place", gift.x, 0.5f, gift.z, 3f, 0.5f);
                f.sound("entity.item.pickup", gift.x, 0.5f, gift.z, 2f, 0.6f);
                frost(f, gift.x, 0.3f, gift.z, 15, 0.8f);
            }
            if (t == burstAt(now)) {
                shatter(f, gift.x, 0.8f, gift.z);
                int crowd = rounds[now].length;
                f.particle("FIREWORK", gift.x, 1, gift.z, Math.max(8, 120 / crowd), 0.6f);
                for (int arm = 0; arm < 4; arm++) {
                    double a = arm * Math.PI / 2 + yaw;
                    for (int s = 2; s < 10; s += 3) frost(f, gift.x + sin(a) * s, 0.6f, gift.z + cos(a) * s, Math.max(2, 24 / crowd), 0.4f);
                }
            }
        }
        if (now >= 0 && t < burstAt(now) && t > landAt(now)) {
            int left = burstAt(now) - t;
            if (left % (left > 20 ? 10 : 4) == 0) f.sound("block.note_block.bell", 0, 2, 0, 3f, left > 20 ? 1.2f : 1.8f);
        }
        if (now >= 0 && t == burstAt(now)) {
            f.sound("entity.firework_rocket.large_blast", 0, 1, 0, 4f, 0.8f);
            f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
            chill(f, 3, 0, 0, YARD);
        }
        if (t == 4) f.notice("Ribbons show where each present bursts", 0x9FE8FF);
    }
}
