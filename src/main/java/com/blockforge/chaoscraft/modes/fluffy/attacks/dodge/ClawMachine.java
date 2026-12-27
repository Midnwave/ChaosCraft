package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You are a prize in a claw machine. A claw lines up one way, then the other, then drops. Soon there
 * are two claws, the second aiming where you are heading, and at the end three fall together.
 */
public class ClawMachine extends ZoneScript {
    private static final float HALF = 7;
    private static final float HIGH = 6.5f;

    private static final class Grab {
        int claw, from, lockZ, hit, up;
        float x, z, fromX, fromZ;
        boolean aimed;
    }

    private final List<Grab> grabs = new ArrayList<>();
    private Bone cabinet, fence;
    private Bone[] bridges, hooks, cables, prizes, caught;
    private int total, made, next, finale;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        total = Math.round(stage.option("grabs"));
        next = stage.warn() - 16;
        finale = -1;
        cabinet = bone();
        float w = HALF + 0.9f;
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? -w : w, z = i < 2 ? -w : w;
            FluffyShapes.candyCane(cabinet, x, z, 7.6f, 0.4f);
        }
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(cabinet, "pink_concrete", 0, 7.8f, side * w, w * 2, 0.4f, 0.4f);
            FluffyShapes.add(cabinet, "pink_concrete", side * w, 7.8f, 0, 0.4f, 0.4f, w * 2);
            FluffyShapes.add(cabinet, "light_blue_stained_glass", side * (w + 0.05f), 1.2f, 0, 0.1f, 2.4f, w * 2);
            FluffyShapes.add(cabinet, "light_blue_stained_glass", 0, 1.2f, side * (w + 0.05f), w * 2, 2.4f, 0.1f);
        }
        for (int i = 0; i < 9; i++) {
            FluffyShapes.add(cabinet, i % 2 == 0 ? "sea_lantern" : "yellow_concrete", -w + i * w / 4, 8.2f, -w, 0.45f, 0.45f, 0.45f);
        }
        bridges = new Bone[3];
        hooks = new Bone[3];
        cables = new Bone[3];
        caught = new Bone[3];
        String[] metal = {"iron_block", "gold_block", "copper_block"};
        for (int i = 0; i < 3; i++) {
            bridges[i] = bone();
            FluffyShapes.add(bridges[i], metal[i], 0, 0, 0, 0.3f, 0.3f, HALF * 2);
            Bone hook = hooks[i] = bone();
            float s = size;
            FluffyShapes.add(hook, metal[i], 0, 1.75f * s, 0, 1.0f * s, 0.6f * s, 1.0f * s);
            for (int k = 0; k < 3; k++) {
                double a = k * Math.PI * 2 / 3;
                float dx = (float) Math.sin(a), dz = (float) Math.cos(a);
                hook.add(FluffyShapes.box(metal[i], dx * 0.85f * s, 1.3f * s, dz * 0.85f * s, 0.26f * s, 0.26f * s, 1.1f * s)
                        .rotY(a).rotX(0.55));
                hook.add(FluffyShapes.box(metal[i], dx * 1.3f * s, 0.6f * s, dz * 1.3f * s, 0.26f * s, 1.1f * s, 0.26f * s));
                hook.add(FluffyShapes.box(metal[i], dx * 1.1f * s, 0.12f * s, dz * 1.1f * s, 0.24f * s, 0.24f * s, 0.6f * s)
                        .rotY(a));
            }
            cables[i] = bone().add(FluffyShapes.box("black_concrete", 0, -0.5f, 0, 0.14f, 1, 0.14f));
            caught[i] = bone();
        }
        FluffyShapes.duck(caught[0], 0.9f);
        FluffyShapes.bunny(caught[1], 1.1f, "white_wool");
        FluffyShapes.yarnBall(caught[2], 0.6f, 0.6f, "magenta_wool", "white_wool");
        prizes = new Bone[8];
        for (int i = 0; i < prizes.length; i++) {
            prizes[i] = bone();
            if (i % 4 == 0) FluffyShapes.duck(prizes[i], 0.7f);
            else if (i % 4 == 1) FluffyShapes.bunny(prizes[i], 0.8f, i < 4 ? "pink_wool" : "brown_wool");
            else if (i % 4 == 2) FluffyShapes.yarnBall(prizes[i], 0.45f, 0.45f, i < 4 ? "cyan_wool" : "lime_wool", "white_wool");
            else FluffyShapes.gift(prizes[i], null, 0.8f, "purple_concrete", "yellow_concrete");
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF, HALF);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    /** The claws speed up as the game goes on. */
    private int period(int number) {
        return Math.max(36, Math.round((52 - number * 1.6f) / stage.speed()));
    }

    @Override
    public int duration() {
        int length = stage.warn() - 16;
        for (int i = 0; i < total; i++) length += period(i);
        return length + 90;
    }

    private Grab last(int claw) {
        for (int i = grabs.size() - 1; i >= 0; i--) if (grabs.get(i).claw == claw) return grabs.get(i);
        return null;
    }

    private Grab start(int claw, int t, float x, float z) {
        Grab before = last(claw);
        Grab grab = new Grab();
        grab.claw = claw;
        grab.from = t;
        grab.lockZ = t + Math.max(10, Math.round(12 / stage.speed()));
        grab.hit = grab.lockZ + Math.max(16, Math.round(20 / stage.speed()));
        grab.up = grab.hit + 8;
        grab.fromX = before == null ? (claw - 1) * 4 : before.x;
        grab.fromZ = before == null ? -HALF + 1 : before.z;
        grab.x = clamp(x);
        grab.z = clamp(z);
        grabs.add(grab);
        return grab;
    }

    private static float clamp(float v) {
        return Math.max(-HALF + 0.3f, Math.min(HALF - 0.3f, v));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Grab grab : grabs) {
            if (grab.aimed && t >= grab.hit && t <= grab.hit + 3) {
                hits.add(new Hit.Circle(grab.x, grab.z, 1.7f * size, 0, 3.5f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < total && t >= next) {
            Actor prey = stage.actors.get(made % stage.actors.size());
            start(0, t, prey.pos.x, prey.pos.z);
            // The second claw goes for where you are going
            if (made >= 3) start(1, t + period(made) / 2, prey.pos.x, prey.pos.z).aimed = false;
            next = t + period(made);
            made++;
            if (made == 4) f.notice("A second claw!", 0xFFAA22);
        }
        if (made == total && finale < 0 && t >= next + 24) {
            finale = t;
            Actor prey = stage.target;
            double a = stage.random.nextDouble() * Math.PI;
            float dx = sin(a) * 3.6f, dz = cos(a) * 3.6f;
            start(0, t, prey.pos.x, prey.pos.z);
            start(1, t, prey.pos.x + dx, prey.pos.z + dz);
            start(2, t, prey.pos.x - dx, prey.pos.z - dz);
            f.notice("JACKPOT!", 0xFFEE33);
            f.sound("ui.toast.challenge_complete", 0, 4, 0, 2f, 1.6f);
        }
        for (Grab grab : grabs) {
            if (t == grab.from && grab.claw == 1 && finale < 0) {
                Actor prey = stage.actors.get(grabs.indexOf(grab) % stage.actors.size());
                grab.x = clamp(prey.pos.x + prey.velocity.x * 16);
            }
            if (t == grab.lockZ) {
                if (finale < 0) {
                    Actor prey = stage.actors.get(Math.max(0, made - 1) % stage.actors.size());
                    grab.z = clamp(grab.claw == 1 ? prey.pos.z + prey.velocity.z * 12 : prey.pos.z);
                }
                grab.aimed = true;
                replan();
                f.sound("block.note_block.pling", grab.x, 5, grab.z, 3f, 1.6f);
            }
            if (t == grab.from) f.sound("block.piston.extend", grab.x, 7, 0, 2f, 1.5f);
            if (t == grab.hit - 6) f.sound("entity.fishing_bobber.throw", grab.x, 5, grab.z, 3f, 0.6f);
            if (t == grab.hit) {
                f.sound("block.anvil.land", grab.x, 0, grab.z, 1.2f, 1.6f);
                f.sound("block.iron_trapdoor.close", grab.x, 0, grab.z, 3f, 0.6f);
                f.particle("CRIT", grab.x, 0.5f, grab.z, 30, 1.2f);
            }
            if (grab.aimed && t >= grab.lockZ && t < grab.hit && t % 3 == 0) {
                f.warn(new Hit.Circle(grab.x, grab.z, 1.7f * size, 0, 3.5f), 0xFF3333);
            }
        }

        float rise = smooth(t / 20f);
        f.bone(cabinet).at(0, -9 * (1 - rise), 0);
        for (int i = 0; i < 3; i++) {
            Grab grab = null;
            for (Grab g : grabs) if (g.claw == i && t >= g.from) grab = g;
            float x = (i - 1) * 4, z = -HALF + 1, y = HIGH;
            boolean full = false;
            if (grab != null) {
                x = lerp(grab.fromX, grab.x, smooth((t - grab.from) / (float) (grab.lockZ - grab.from)));
                z = grab.aimed ? lerp(grab.fromZ, grab.z, smooth((t - grab.lockZ) / 9f)) : grab.fromZ;
                if (t >= grab.hit - 6 && t < grab.hit) y = lerp(HIGH, 0, (t - grab.hit + 6) / 6f);
                else if (t >= grab.hit && t < grab.up) y = 0;
                else if (t >= grab.up) {
                    y = lerp(0, HIGH, smooth((t - grab.up) / 10f));
                    full = t < grab.up + 14;
                }
            }
            y += 4 * (1 - rise);
            f.bone(bridges[i]).at(x, 7.5f + i * 0.12f + 4 * (1 - rise), 0);
            Frame.State hook = f.bone(hooks[i]).at(x, y, z).rotY(i * 0.5 + (y < HIGH - 0.1f ? 0 : t * 0.02));
            if (grab != null && t >= grab.hit - 6 && t < grab.hit + 4) hook.danger();
            if (grab != null && t >= grab.hit && t < grab.up) hook.scale(0.85f, 1, 0.85f);
            f.bone(cables[i]).at(x, 7.4f, z).scale(1, Math.max(0.1f, 7.4f - y - 1.9f * size), 1);
            Frame.State plush = f.bone(caught[i]).at(x, y + 0.1f, z);
            if (!full) plush.hide();
        }
        for (int i = 0; i < prizes.length; i++) {
            double a = i * Math.PI / 4 + 0.3;
            float r = i % 2 == 0 ? 6.2f : 5.0f;
            f.bone(prizes[i]).at((float) Math.sin(a) * r, -1.5f * (1 - rise), (float) Math.cos(a) * r).rotY(a + Math.PI);
        }
        if (t == 4) f.notice("Don't be the prize!", 0xFF77CC);
        if (t % 20 == 0) f.sound("block.note_block.bit", 0, 6, 0, 1f, (t / 20) % 2 == 0 ? 1.2f : 1.5f);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
