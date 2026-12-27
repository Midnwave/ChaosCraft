package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A grinning mask as big as you rushes your face. Gold eyes are bluffing: it stops a hand's width short
 * if you do not so much as twitch. Red eyes mean it, so step out of the way.
 */
final class GlassNerves extends ReflexHunt {
    private static final float OFF = 9, SHORT = 1.4f;

    private Bone mask, gold, red;
    private boolean[] bluff;
    private float[] angle;
    private int lunges, show, fly, cycle, first;
    private float wide, x, z, fromX, fromZ, dirX, dirZ, facing;

    @Override
    protected void build() {
        lunges = count("lunges");
        show = span(stage.option("show-ticks"), 14);
        fly = span(12, 10);
        cycle = show + fly + 14;
        first = Math.max(2, stage.warn() - show);
        wide = stage.option("mask-width") * big();
        bluff = new boolean[lunges];
        angle = new float[lunges];
        int flip = stage.random.nextInt(2);
        bluff[flip] = true;
        for (int left = Math.min(count("bluffs"), lunges - 2) - 1, tries = 0; left > 0 && tries < 200; tries++) {
            int i = 2 + stage.random.nextInt(Math.max(1, lunges - 2));
            if (i < lunges && !bluff[i]) {
                bluff[i] = true;
                left--;
            }
        }
        for (int i = 0; i < lunges; i++) angle[i] = roll(0, TAU);

        float s = wide / 1.8f;
        mask = bone();
        Sculpt.face(mask, "smooth_quartz", s);
        Sculpt.horns(mask, "crimson_stem", 0.9f * s, 0.45f * s, 0.8f * s);
        box(mask, "purple_wool", -0.85f * s, 0, 0.2f, 0.2f, 1.9f * s, 0.2f);
        box(mask, "purple_wool", 0.85f * s, 0, 0.2f, 0.2f, 1.9f * s, 0.2f);
        gold = bone();
        Sculpt.pupils(gold, "gold_block", s, 0.34f);
        red = bone();
        Sculpt.pupils(red, "redstone_block", s, 0.34f);
        for (int side = -1; side <= 1; side += 2) {
            red.add(part("redstone_block", side * 0.36f * s, 0.48f * s, -0.24f * s, 0.55f * s, 0.1f * s, 0.05f * s)
                    .rotZ(0));
        }
        float[] start = polar(angle[0], OFF);
        x = start[0];
        z = start[1];
    }

    @Override
    public int duration() {
        return first + lunges * cycle + 10;
    }

    private int index(int t) {
        return Math.max(0, Math.min(lunges - 1, (t - first) / cycle));
    }

    @Override
    protected List<Hit> live(int t) {
        if (t < first) return List.of();
        int i = index(t);
        int since = t - first - i * cycle - show;
        if (!bluff[i] || since < 0 || since >= fly + 8) return List.of();
        return List.of(new Hit.Motion(victim(i).pos.x, victim(i).pos.z, 1.5f));
    }

    @Override
    protected void step(int t, Frame f) {
        int i = index(t);
        int into = t - first - i * cycle;
        Actor prey = victim(i);
        int lock = show - 6;
        float y = 1.6f;
        if (into < lock) {
            float[] at = polar(angle[i], OFF);
            float ease = clamp01(0.2f + Math.max(0, into) / 8f);
            x = lerp(x, prey.pos.x + at[0], ease);
            z = lerp(z, prey.pos.z + at[1], ease);
            facing = bearing(x, z, prey.pos.x, prey.pos.z);
            if (into == 0) {
                f.particle("LARGE_SMOKE", x, 1.6f, z, 30, 0.8f);
                f.sound(bluff[i] ? "block.amethyst_block.chime" : "entity.wither.ambient", x, 2, z, 4,
                        bluff[i] ? 0.6f : 1.8f);
            }
        }
        if (into == lock) {
            float[] aim = ahead(prey, show - lock + Math.round(fly * 0.75f), 8.5f);
            facing = bearing(x, z, aim[0], aim[1]);
            fromX = x;
            fromZ = z;
            dirX = sin(facing);
            dirZ = cos(facing);
            if (!bluff[i]) {
                float speed = OFF / (fly * 0.75f);
                for (int k = 0; k < fly + 4; k++) {
                    float mid = (k + 0.5f) * speed;
                    threats.addUnmarked(new Hit.Rect(fromX + dirX * mid, fromZ + dirZ * mid, wide / 2,
                            speed / 2 + 0.3f, facing, -1, 3), t + show - lock + k, 1);
                }
            }
        }
        int since = into - show;
        if (!bluff[i] && into >= lock && into < show + fly) {
            outline(t, f, new Hit.Lane(fromX, fromZ, fromX + dirX * 17, fromZ + dirZ * 17, wide, 0, 3), 0xFF2020);
        }
        if (bluff[i] && into >= lock && since < fly + 8) outline(t, f, new Hit.Circle(prey.pos.x, prey.pos.z, 0.6f, 0, 1), 0xFFD040);

        if (since >= 0) {
            if (since == 0) f.sound("entity.ghast.scream", x, 2, z, 3, 1.5f);
            if (bluff[i]) {
                float toX = prey.pos.x + sin(angle[i]) * SHORT, toZ = prey.pos.z + cos(angle[i]) * SHORT;
                float go = smooth(since / (float) fly);
                if (since == 0) {
                    fromX = x;
                    fromZ = z;
                }
                x = lerp(fromX, toX, go);
                z = lerp(fromZ, toZ, go);
                facing = bearing(x, z, prey.pos.x, prey.pos.z);
                if (since >= fly) y += sin(t * 2.4f) * 0.05f;
                if (since == fly + 2) f.sound("entity.witch.celebrate", x, 2, z, 3, 1.7f);
                if (since == fly + 8) f.particle("POOF", x, 1.6f, z, 30, 0.8f);
            } else if (since < fly + 4) {
                float gone = since * (OFF / (fly * 0.75f));
                x = fromX + dirX * gone;
                z = fromZ + dirZ * gone;
                f.particle("FLAME", x - dirX, y, z - dirZ, 8, 0.6f);
                if (since == fly * 3 / 4) f.sound("entity.player.attack.sweep", x, y, z, 4, 0.6f);
            }
        }
        boolean there = into >= 0 && since < (bluff[i] ? fly + 8 : fly + 4);
        float grow = smooth(into / 7f);
        float rise = -5 * (1 - smooth(t / 12f));
        Frame.State face = put(f, mask, x, y + rise, z).rotY(facing + PI).scale(grow);
        Frame.State one = put(f, gold, x, y + rise, z).rotY(facing + PI).scale(grow);
        Frame.State two = put(f, red, x, y + rise, z).rotY(facing + PI).scale(grow);
        if (!there) {
            face.hide();
            one.hide();
            two.hide();
        } else if (bluff[i]) two.hide();
        else one.hide();
        if (there && into < show && t % 3 == 0) {
            f.dust(bluff[i] ? 0xFFD020 : 0xFF1010, x + sin(facing) * 0.7f, y + 0.3f, z + cos(facing) * 0.7f, 6, 0.4f, 1.3f);
        }
        if (t == 4) f.notice("Gold eyes: do not move. Red eyes: step aside", 0xFFE060);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
