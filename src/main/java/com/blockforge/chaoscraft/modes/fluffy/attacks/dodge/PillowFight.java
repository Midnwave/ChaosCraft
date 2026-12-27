package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Two giant teddies have a pillow fight with you in the middle: lobbed pillows that flatten a spot,
 * a bolster spun flat at your head and one rolled along the floor at your feet.
 */
public class PillowFight extends ZoneScript {
    private static final float HALF_X = 6;
    private static final float HALF_Z = 7;
    private static final float FAR = 10;
    private static final int LOB = 0, SPIN = 1, SKID = 2;
    private static final int WIND = 18;

    private static final class Throw {
        int kind, side, from, go, lands;
        float x, z, dx, dz, reach;
    }

    private final List<Throw> throwsMade = new ArrayList<>();
    private Bone[] bodies, heads, arms, pillows, bolsters, lows;
    private Bone rug, fence;
    private int total, next;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        total = Math.round(stage.option("throws"));
        next = Math.max(1, stage.warn() - WIND - 4);
        bodies = new Bone[2];
        heads = new Bone[2];
        arms = new Bone[2];
        String[] fur = {"brown_wool", "orange_terracotta"};
        String[] shirt = {"red_wool", "blue_wool"};
        for (int i = 0; i < 2; i++) {
            bodies[i] = bone();
            FluffyShapes.ball(bodies[i], fur[i], 0, 1.9f, 0, 2.0f);
            FluffyShapes.disc(bodies[i], shirt[i], 0, 2.2f, 0, 2.05f, 1.3f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(bodies[i], fur[i], side * 1.3f, 0.55f, 1.6f, 1.2f, 1.1f, 2.0f);
                FluffyShapes.add(bodies[i], "white_terracotta", side * 1.3f, 0.6f, 2.65f, 0.9f, 0.8f, 0.14f);
            }
            heads[i] = bone();
            FluffyShapes.teddyHead(heads[i], 0, 1.5f, fur[i], "white_terracotta");
            arms[i] = bone();
            FluffyShapes.add(arms[i], fur[i], 0, 0, 1.1f, 0.85f, 0.85f, 2.6f);
            FluffyShapes.ball(arms[i], fur[i], 0, 0, 2.5f, 0.65f);
        }
        pillows = new Bone[3];
        bolsters = new Bone[2];
        lows = new Bone[2];
        String[] cloth = {"white_wool", "pink_wool", "light_blue_wool"};
        for (int i = 0; i < 3; i++) {
            pillows[i] = bone();
            FluffyShapes.pillow(pillows[i], 0.4f, 3.0f * size, 3.0f * size, cloth[i], "yellow_wool");
        }
        for (int i = 0; i < 2; i++) {
            bolsters[i] = bone();
            bolster(bolsters[i], 0, "magenta_wool", "white_wool", 0.75f);
            lows[i] = bone();
            bolster(lows[i], 0, "lime_wool", "yellow_wool", 0.55f);
        }
        rug = bone();
        for (int i = 0; i < 7; i++) {
            FluffyShapes.add(rug, i % 2 == 0 ? "purple_wool" : "pink_wool", 0, 0.01f + i * 0.002f, 0,
                    HALF_X * 2 - i * 1.6f, 0.02f, HALF_Z * 2 - i * 1.8f);
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF_X + 0.4f, HALF_Z + 0.4f);
    }

    private static void bolster(Bone b, float y, String cloth, String trim, float thick) {
        for (int i = -2; i <= 2; i++) {
            FluffyShapes.add(b, i % 2 == 0 ? cloth : trim, i, y, 0, 1.0f, thick, thick);
            b.add(FluffyShapes.box(i % 2 == 0 ? cloth : trim, i, y, 0, 1.0f, thick, thick).rotX(Math.PI / 4));
        }
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, "gold_block", side * 2.65f, y, 0, 0.3f, thick * 0.4f, thick * 0.4f);
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    private int gap() {
        return Math.max(26, Math.round(34 / stage.speed()));
    }

    @Override
    public int duration() {
        return stage.warn() + total * Math.max(gap(), Math.round(17 / flying()) + 6) + 90;
    }

    private float flying() {
        return Math.max(0.3f, Math.min(0.45f, 0.38f * stage.speed()));
    }

    private void launch(int t) {
        int number = throwsMade.size();
        Actor prey = stage.actors.get(number % stage.actors.size());
        Throw it = new Throw();
        it.side = number % 2 == 0 ? 1 : -1;
        it.kind = number < 3 ? number : stage.random.nextInt(3);
        it.from = t;
        it.go = t + WIND;
        float sz = it.side * (FAR - 1.5f);
        float dx = prey.pos.x, dz = prey.pos.z - sz, length = Math.max(0.5f, (float) Math.hypot(dx, dz));
        it.dx = dx / length;
        it.dz = dz / length;
        it.x = prey.pos.x;
        it.z = prey.pos.z;
        // A bolster bursts a few blocks past where it was aimed, so two never cross
        it.reach = length + 2.5f;
        it.lands = it.go + (it.kind == LOB ? Math.max(24, Math.round(30 / stage.speed())) : Math.round(it.reach / flying()));
        throwsMade.add(it);
        replan();
    }

    /** The middle of a flying bolster, or null when it is not in the air. */
    private float[] at(Throw it, int t) {
        float gone = (t - it.go) * flying();
        float sz = it.side * (FAR - 1.5f);
        if (gone < 0 || gone > it.reach) return null;
        return new float[]{it.dx * gone, sz + it.dz * gone};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Throw it : throwsMade) {
            if (it.kind == LOB) {
                if (t >= it.lands && t <= it.lands + 2) hits.add(new Hit.Circle(it.x, it.z, 2.0f * size, 0, 3));
                continue;
            }
            float[] p = at(it, t);
            if (p == null) continue;
            float px = it.dz * 2.5f, pz = -it.dx * 2.5f;
            boolean high = it.kind == SPIN;
            hits.add(new Hit.Lane(p[0] - px, p[1] - pz, p[0] + px, p[1] + pz, 0.8f, high ? 1.58f : 0, high ? 2.5f : 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (throwsMade.size() < total && t >= next) {
            launch(t);
            // The next one is thrown only after this one is out of the way
            next = Math.max(t + gap(), throwsMade.get(throwsMade.size() - 1).lands - WIND + 8);
        }
        float rise = smooth(t / 18f);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            float z = side * FAR;
            float yaw = side > 0 ? (float) Math.PI : 0;
            float drop = -7 * (1 - rise);
            float wind = 0;
            for (Throw it : throwsMade) {
                if (it.side != side || t < it.from || t > it.go + 10) continue;
                wind = t < it.go ? smooth((t - it.from) / (float) WIND) : -smooth((t - it.go) / 4f) + smooth((t - it.go - 4) / 6f);
            }
            f.bone(bodies[i]).at(0, drop, z).rotY(yaw);
            f.bone(heads[i]).at(0, 4.9f + drop + sin(t * 0.1 + i * 2) * 0.1f, z).rotY(yaw)
                    .rotY((float) Math.atan2(stage.target.pos.x, -side * (stage.target.pos.z - z)) * -side);
            Vector3f shoulder = new Vector3f(2.1f, 3.1f, 0.2f).rotateY(yaw);
            f.bone(arms[i]).at(shoulder.x, shoulder.y + drop, z + shoulder.z).rotY(yaw).rotX(0.5f - 2.0f * wind);
        }

        int pillow = 0, spin = 0, skid = 0;
        for (Throw it : throwsMade) {
            float sz = it.side * (FAR - 1.5f);
            if (it.kind == LOB) {
                if (t >= it.go && t <= it.lands + 14 && pillow < pillows.length) {
                    float k = clamp01((t - it.go) / (float) (it.lands - it.go));
                    Frame.State soft = f.bone(pillows[pillow++]).at(lerp(0, it.x, k),
                            4.5f * (1 - k) + sin(Math.PI * k) * 5, lerp(sz, it.z, k)).rotY(t * 0.2).rotX(k < 1 ? k * Math.PI * 2 : 0);
                    if (k < 1) soft.danger();
                    else soft.scale(1.2f, t - it.lands < 4 ? 0.5f : 0.7f, 1.2f);
                }
                if (t >= it.go && t < it.lands && t % 4 == 0) f.warn(new Hit.Circle(it.x, it.z, 2.0f * size, 0, 3), 0xFF6688);
                if (t == it.lands) {
                    f.sound("block.wool.fall", it.x, 0, it.z, 3f, 0.5f);
                    f.sound("entity.generic.explode", it.x, 0, it.z, 0.7f, 1.5f);
                    f.particle("CLOUD", it.x, 0.4f, it.z, 40, 1.6f);
                    for (int k = 0; k < 14; k++) f.dust(0xFFFFFF, it.x, 0.8f + k % 3 * 0.5f, it.z, 2, 1.8f, 1.6f);
                }
            } else {
                float[] p = at(it, t);
                boolean high = it.kind == SPIN;
                if (t >= it.from && t < it.go) {
                    Bone[] set = high ? bolsters : lows;
                    int slot = high ? spin : skid;
                    if (slot < set.length) {
                        f.bone(set[slot]).at(0, high ? 4.6f : 0.4f, sz).rotY((float) Math.atan2(it.dx, it.dz))
                                .scale(smooth((t - it.from) / 10f));
                        if (high) spin++;
                        else skid++;
                    }
                    if (t % 4 == 0) {
                        f.warn(new Hit.Lane(0, sz, it.dx * 17, sz + it.dz * 17, 5, high ? 1.58f : 0, high ? 2.5f : 0.55f),
                                high ? 0x66CCFF : 0x88FF44);
                    }
                } else if (p != null) {
                    Bone[] set = high ? bolsters : lows;
                    int slot = high ? spin : skid;
                    if (slot < set.length) {
                        float yaw = (float) Math.atan2(it.dx, it.dz);
                        float settle = smooth((t - it.go) / 6f);
                        Frame.State bar = f.bone(set[slot]).at(p[0], high ? 2.0f + 2.6f * (1 - settle) : 0.3f, p[1]).rotY(yaw);
                        bar.rotX((t - it.go) * (high ? 0.2 : 0.55)).danger();
                        if (high) spin++;
                        else skid++;
                        if (t % 3 == 0) f.particle(high ? "SWEEP_ATTACK" : "POOF", p[0], high ? 2 : 0.2f, p[1], 3, 1.6f);
                    }
                }
            }
            if (t == it.from) {
                String call = it.kind == LOB ? "Lob!" : it.kind == SPIN ? "Spinner: DUCK!" : "Roller: JUMP!";
                f.notice(call, it.kind == LOB ? 0xFF6688 : it.kind == SPIN ? 0x66CCFF : 0x88FF44);
                f.sound("block.note_block.bell", 0, 4, sz, 3f, it.kind == LOB ? 0.8f : it.kind == SPIN ? 1.6f : 1.1f);
            }
            if (t == it.go) f.sound("entity.player.attack.sweep", 0, 4, sz, 3f, 0.6f);
        }
        for (int i = pillow; i < pillows.length; i++) f.bone(pillows[i]).hide();
        for (int i = spin; i < bolsters.length; i++) f.bone(bolsters[i]).hide();
        for (int i = skid; i < lows.length; i++) f.bone(lows[i]).hide();
        f.bone(rug).at(0, -0.3f * (1 - rise), 0);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
