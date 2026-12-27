package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The ground forgets it is heavy. Rocks burst up out of it, hang, and drift down somewhere else; the
 * big ones shake the floor as they land, and the most moonsick has rocks tearing loose underfoot.
 */
final class WeightlessHail extends MoonDodge {
    private static final float YARD = 11;
    private static final float WAVE = 0.3f;

    private static final class Rock {
        int up, down;
        float ax, az, bx, bz;
        boolean big;
    }

    private final List<Rock> rocks = new ArrayList<>();
    private final List<Bone> stones = new ArrayList<>();
    private int waves, each, flight, apart, next, wave;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        each = Math.round(stage.option("rocks"));
        flight = ticks(stage.option("float-ticks"), 26);
        apart = ticks(stage.option("wave-gap-ticks"), 44);
        next = 2;
        for (int i = 0; i < 2 * each + 6; i++) {
            Bone stone = bone();
            orb(stone, i % 3 == 0 ? "cobbled_deepslate" : i % 3 == 1 ? "end_stone" : "calcite", 0.6f, 0, 0, 0);
            stones.add(stone);
        }
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    @Override
    public int duration() {
        return stage.warn() + waves * apart + flight + 50;
    }

    private float[] near(float x, float z, float min, float max) {
        for (int i = 0; i < 30; i++) {
            float a = stage.random.nextFloat() * TAU, r = min + stage.random.nextFloat() * (max - min);
            float nx = x + sin(a) * r, nz = z + cos(a) * r;
            if (Math.hypot(nx, nz) <= YARD - 1) return new float[]{nx, nz};
        }
        return new float[]{x * 0.4f, z * 0.4f};
    }

    private void throwUp(int at, float x, float z, boolean big) {
        Rock rock = new Rock();
        rock.up = at;
        rock.down = at + flight;
        rock.ax = x;
        rock.az = z;
        float[] to = near(x, z, 3, 6);
        rock.bx = to[0];
        rock.bz = to[1];
        rock.big = big;
        rocks.add(rock);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < next || wave >= waves) return;
        int start = stage.warn() + wave * apart;
        // Two tear loose under whoever the moon has most hold of
        Actor heavy = UniqueKit.heaviest(stage);
        throwUp(start + 2, heavy.pos.x, heavy.pos.z, false);
        float[] beside = near(heavy.pos.x, heavy.pos.z, 1.8f, 2.6f);
        throwUp(start + 8, beside[0], beside[1], false);
        for (int i = 2; i < each; i++) {
            float[] spot = near(0, 0, 0, YARD - 1.5f);
            throwUp(start + 2 + i * 3, spot[0], spot[1], i % 4 == 2);
        }
        wave++;
        next = stage.warn() + wave * apart - 24;
        replan();
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Rock rock : rocks) {
            if (t >= rock.up && t < rock.up + 3) hits.add(new Hit.Circle(rock.ax, rock.az, 1.15f, 0, 3));
            if (t >= rock.down && t < rock.down + 3) {
                hits.add(new Hit.Circle(rock.bx, rock.bz, rock.big ? 1.9f : 1.4f, 0, 3));
            }
            if (!rock.big) continue;
            float radius = (t - rock.down) * WAVE + 1.9f;
            if (t >= rock.down + 2 && radius < 5) hits.add(new Hit.Ring(rock.bx, rock.bz, radius, 0.7f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        int slot = 0;
        for (Rock rock : rocks) {
            if (t < rock.up - 12 || t > rock.down + 4 || slot >= stones.size()) continue;
            float u = clamp((t - rock.up) / (float) flight, 0, 1);
            float x = lerp(rock.ax, rock.bx, u), z = lerp(rock.az, rock.bz, u);
            float y = t < rock.up ? -0.4f + (t - rock.up + 12) / 24f : 0.5f + sin(PI * u) * 5;
            f.bone(stones.get(slot++)).at(x, y, z).rotX(t * 0.07 + slot).rotY(slot).scale(rock.big ? 1.6f : 1);
            if (t < rock.up && t % 3 == 0) f.particle("SMOKE", rock.ax, 0.2f, rock.az, 4, 0.5f);
            if (t == rock.up) {
                f.particle("EXPLOSION", rock.ax, 0.4f, rock.az, 1, 0.2f);
                f.sound("block.gravel.break", rock.ax, 0.5f, rock.az, 2f, 0.6f);
            }
            if (t < rock.down && t >= rock.down - 24 && t % 5 == 0) {
                dustRing(f, FROST, rock.bx, 0.12f, rock.bz, rock.big ? 1.9f : 1.4f, 10);
            }
            if (t == rock.down) burst(f, rock.bx, 0.4f, rock.bz, rock.big ? 2f : 0.9f);
        }
        for (int i = slot; i < stones.size(); i++) f.bone(stones.get(i)).hide();
        if (t == 4) f.sound("block.conduit.activate", 0, 1, 0, 5f, 0.5f);
        if (t >= stage.warn() && (t - stage.warn()) % apart == 0 && t < stage.warn() + waves * apart) {
            f.sound("entity.breeze.jump", 0, 1, 0, 4f, 0.6f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 5);
    }
}
