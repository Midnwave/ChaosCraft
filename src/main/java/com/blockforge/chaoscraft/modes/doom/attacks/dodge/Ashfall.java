package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The sky fills with ash that buries whoever stops moving, while red-hot pumice rolls in from the
 * walls straight at you. Never stand still, and hop each boulder as it reaches your feet.
 */
public class Ashfall extends DoomZones {
    private static final float YARD = 10;
    private static final float START = -13;
    private static final float ROLL = 0.55f;

    private Bone[] clouds, rocks, mounds;
    private Bone grave;
    private float[][] aims;
    private float[] headings;
    private final float[][] trail = new float[14][];
    private int dropped;

    @Override
    protected void build() {
        int count = Math.round(stage.option("boulders"));
        aims = new float[count][];
        headings = new float[count];
        clouds = new Bone[7];
        for (int i = 0; i < clouds.length; i++) {
            clouds[i] = bone();
            for (int k = 0; k < 7; k++) {
                String block = k % 3 == 0 ? "gray_concrete_powder" : k % 3 == 1 ? "light_gray_concrete_powder" : "tuff";
                clouds[i].add(Kit.block(block, stage.random.nextFloat() * 4 - 2, stage.random.nextFloat() * 0.8f,
                        stage.random.nextFloat() * 4 - 2, 1.4f + stage.random.nextFloat(), 0.8f, 1.4f + stage.random.nextFloat())
                        .rotY(k));
            }
        }
        rocks = new Bone[count];
        for (int i = 0; i < count; i++) {
            rocks[i] = bone();
            float s = stage.size();
            rocks[i].add(Kit.block("tuff", 0, 0, 0, 1.6f * s, 0.75f, 0.75f));
            rocks[i].add(Kit.block("tuff", 0, 0, 0, 1.55f * s, 0.75f, 0.75f).rotX(Math.PI / 4));
            rocks[i].add(Kit.block("magma_block", 0, 0, 0, 1.7f * s, 0.45f, 0.45f).rotX(Math.PI / 8));
            rocks[i].add(Kit.block("cobbled_deepslate", 0.3f, 0, 0, 0.5f, 0.82f, 0.5f).rotX(1.1).rotY(0.4));
        }
        mounds = new Bone[trail.length];
        for (int i = 0; i < mounds.length; i++) {
            mounds[i] = bone();
            mounds[i].add(Kit.block("light_gray_concrete_powder", 0, 0.1f, 0, 1.1f, 0.2f, 1.1f).rotY(0.5));
            mounds[i].add(Kit.block("gray_concrete_powder", 0.1f, 0.22f, -0.1f, 0.6f, 0.16f, 0.6f).rotY(1.2));
        }
        grave = bone();
        for (int i = 0; i < 4; i++) {
            float w = 1.8f - i * 0.35f;
            grave.add(Kit.block(i % 2 == 0 ? "gray_concrete_powder" : "light_gray_concrete_powder", 0, 0.25f + i * 0.45f, 0,
                    w, 0.5f, w).rotY(i * 0.6));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int apart() {
        return ticks(stage.option("every"));
    }

    private int locks(int i) {
        return stage.warn() + i * apart();
    }

    private float pace() {
        return ROLL * Math.min(1.25f, stage.speed());
    }

    @Override
    public int duration() {
        return locks(aims.length - 1) + (int) Math.ceil(26 / pace()) + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + 10) hits.add(new Hit.Idle(0, 0, 16));
        for (int i = 0; i < aims.length; i++) {
            if (aims[i] == null) continue;
            float along = START + (t - locks(i)) * pace();
            if (along < START || along > -START) continue;
            float s = sin(headings[i]), c = cos(headings[i]);
            float x = aims[i][0] + s * along, z = aims[i][1] + c * along;
            double across = headings[i] + Math.PI / 2;
            hits.add(Kit.lane(x, z, across, -0.85f * stage.size(), 0.85f * stage.size(), 0.6f, 0, 0.85f));
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xDD8844;
    }

    @Override
    protected void draw(int t, Frame f) {
        Actor who = stage.target;
        for (int i = 0; i < aims.length; i++) {
            if (t != locks(i)) continue;
            // Aimed a little ahead of where you are walking
            aims[i] = Kit.within(who.pos.x + who.velocity.x * 10, who.pos.z + who.velocity.z * 10, 0, 0, YARD - 1);
            headings[i] = (float) (stage.random.nextDouble() * Kit.TAU);
            replan();
            float s = sin(headings[i]), c = cos(headings[i]);
            sound(f, "block.gravel.break", aims[i][0] + s * START, aims[i][1] + c * START, 4f, 0.5f);
            sound(f, "block.basalt.break", who.pos.x, who.pos.z, 2f, 0.5f);
        }
        for (int i = 0; i < aims.length; i++) {
            Frame.State rock = put(f, rocks[i], 0, 0, 0);
            float along = aims[i] == null ? -100 : START + (t - locks(i)) * pace();
            if (along < START || along > -START) {
                rock.hide();
                continue;
            }
            float s = sin(headings[i]), c = cos(headings[i]);
            float x = aims[i][0] + s * along, z = aims[i][1] + c * along;
            rock.pos.set(x, ground + 0.42f, z);
            rock.rotY(headings[i]).rotX(t * 0.45);
            if (t % 3 == 0) {
                burst(f, "LARGE_SMOKE", x - s, 0.3f, z - c, 3, 0.3f);
                burst(f, "FLAME", x, 0.4f, z, 2, 0.5f);
                sound(f, "block.netherrack.break", x, z, 1.5f, 0.6f);
            }
        }

        float cover = smooth(t / (stage.warn() * 0.9f));
        for (int i = 0; i < clouds.length; i++) {
            double a = Kit.TAU * i / 6 + t * 0.006;
            float r = i == 6 ? 0 : 6.5f;
            put(f, clouds[i], sin(a) * r, 10 + (i % 3) * 0.6f, cos(a) * r).rotY(t * 0.01 + i).scale(cover * 1.2f);
        }
        if (t % 2 == 0) {
            for (int i = 0; i < 24; i++) {
                double a = stage.random.nextDouble() * Kit.TAU;
                float d = stage.random.nextFloat() * 10;
                burst(f, i % 2 == 0 ? "WHITE_ASH" : "ASH", sin(a) * d, stage.random.nextFloat() * 6, cos(a) * d, 4, 1.2f);
            }
        }
        if (t % 9 == 0 && t > 10) {
            trail[dropped % trail.length] = new float[]{who.pos.x, who.pos.z};
            dropped++;
        }
        for (int i = 0; i < mounds.length; i++) {
            Frame.State mound = put(f, mounds[i], trail[i] == null ? 0 : trail[i][0], 0, trail[i] == null ? 0 : trail[i][1]);
            if (trail[i] == null) mound.hide();
        }
        // The pile climbing round someone who has stopped
        Frame.State pile = put(f, grave, who.pos.x, 0, who.pos.z);
        if (t < stage.warn() || who.still < 3) pile.hide();
        else pile.scale(1, Math.min(1, who.still / 8f), 1);
        if (t == 0) {
            f.notice("Do not stop moving!", 0xDDDDDD);
            sound(f, "entity.warden.emerge", 0, 0, 2f, 0.6f);
        }
        if (t % 20 == 0) sound(f, "block.sand.break", who.pos.x, who.pos.z, 2f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    /** Walk a steady circle, so you are never still, and hop whatever is about to reach your feet. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 4) return Coach.NONE;
        float phi = Kit.angle(me.pos.x, me.pos.z) + 0.5f;
        float x = sin(phi) * 3.5f, z = cos(phi) * 3.5f;
        Coach walk = Coach.go(x, z, "Keep moving!");
        if (me.air > 0.001f) return walk;
        float px = me.pos.x, pz = me.pos.z;
        for (int k = 0; k <= 4; k++) {
            float dx = x - px, dz = z - pz;
            float far = (float) Math.hypot(dx, dz);
            if (far > 1e-4f) {
                px += dx / far * Math.min(Sim.WALK, far);
                pz += dz / far * Math.min(Sim.WALK, far);
            }
            for (Hit hit : at(t + k)) {
                // A little margin, as the path bends while walking it
                if (hit instanceof Hit.Lane lane && fromLine(px, pz, lane.x1(), lane.z1(), lane.x2(), lane.z2())
                        <= lane.width() / 2 + Actor.RADIUS + 0.2f) {
                    return walk.andJump();
                }
            }
        }
        return walk;
    }
}
