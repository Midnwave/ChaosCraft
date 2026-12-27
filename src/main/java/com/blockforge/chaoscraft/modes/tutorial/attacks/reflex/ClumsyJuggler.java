package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The clumsy juggler drops their clubs one, two, three, each where you are heading, then knocks a
 * barrel over: keep stepping to the beat, then jump.
 */
class ClumsyJuggler extends Drill {
    private static final float JX = 0, JZ = 8, ROLL = 14;
    private static final int AIR = 24, AFTER = 16, REST = 40;

    private Bone juggler, nose, barrel;
    private final Bone[] clubs = new Bone[5];
    private int volleys, each, tempo, cycle;
    private float speed, wide;
    private Vector3f[][] aims;
    private Vector3f[] ways;

    @Override
    protected void build() {
        volleys = Math.round(stage.option("volleys"));
        each = Math.round(stage.option("clubs"));
        tempo = beat(stage.option("beat-ticks"), 9);
        speed = Math.max(0.24f, Math.min(0.45f, 0.3f * stage.speed()));
        wide = 1.0f * Math.max(0.8f, Math.min(1.3f, stage.size()));
        cycle = each * tempo + AFTER + REST;
        aims = new Vector3f[volleys][each];
        ways = new Vector3f[volleys];

        juggler = Kit.buddy(bone(), 1.15f, "yellow_wool", "purple_wool");
        nose = bone();
        nose.add(Kit.box("red_concrete", 0, 2.52f, 0.46f, 0.24f, 0.24f, 0.2f));
        for (int side = -1; side <= 1; side += 2) {
            nose.add(Kit.box("orange_wool", side * 0.55f, 2.75f, 0, 0.34f, 0.5f, 0.5f));
            nose.add(Kit.box("red_concrete", side * 0.3f, 0.1f, 0.4f, 0.5f, 0.22f, 0.7f));
            nose.add(Kit.box("light_blue_concrete", 0, 1.45f + side * 0.28f, 0.31f, 0.2f, 0.2f, 0.06f));
        }
        for (int k = 0; k < clubs.length; k++) {
            Bone club = bone();
            String colour = Toy.BRIGHT[(k * 3) % 8];
            club.add(Kit.box("white_concrete", 0, -0.45f, 0, 0.18f, 0.5f, 0.18f));
            club.add(Kit.box(colour, 0, 0.1f, 0, 0.46f, 0.65f, 0.46f));
            club.add(Kit.box("white_concrete", 0, 0.5f, 0, 0.34f, 0.18f, 0.34f));
            club.add(Kit.box(colour, 0, -0.74f, 0, 0.28f, 0.12f, 0.28f));
            clubs[k] = club;
        }
        // Its axle runs along x, and it rolls toward +z
        barrel = bone();
        barrel.add(Kit.box("stripped_spruce_wood", 0, 0, 0, 3.1f, 0.72f, 0.72f));
        barrel.add(Kit.box("stripped_spruce_wood", 0, 0, 0, 3.09f, 0.71f, 0.71f).rotX(Math.PI / 4));
        for (float x : new float[]{-1.2f, 0, 1.2f}) {
            barrel.add(Kit.box("iron_block", x, 0, 0, 0.14f, 0.78f, 0.78f));
            barrel.add(Kit.box("iron_block", x, 0, 0, 0.13f, 0.77f, 0.77f).rotX(Math.PI / 4));
        }
        yard(Fence.circle(0, 0, 6));
    }

    private int begins(int v) {
        return stage.warn() - 8 + v * cycle;
    }

    private int tossed(int v, int k) {
        return begins(v) + k * tempo;
    }

    private int rolled(int v) {
        return begins(v) + each * tempo + AFTER;
    }

    @Override
    public int duration() {
        return rolled(volleys - 1) + (int) Math.ceil(ROLL / speed) + 16;
    }

    /** The middle of a volley's barrel at tick t, or null when it is not rolling. */
    private Vector3f rolling(int v, int t) {
        if (ways[v] == null) return null;
        float gone = (t - rolled(v)) * speed;
        if (gone < 0 || gone > ROLL) return null;
        return new Vector3f(ways[v]).mul(1.4f + gone).add(JX, 0, JZ);
    }

    private Hit under(int v, Vector3f at) {
        float px = ways[v].z * 1.35f, pz = -ways[v].x * 1.35f;
        return new Hit.Lane(at.x + px, at.z + pz, at.x - px, at.z - pz, 0.6f, 0, 0.55f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int v = 0; v < volleys; v++) {
            for (int k = 0; k < each; k++) {
                int down = tossed(v, k) + AIR;
                if (aims[v][k] != null && t >= down && t < down + 3) {
                    hits.add(new Hit.Circle(aims[v][k].x, aims[v][k].z, wide, 0, 2.5f));
                }
            }
            Vector3f at = rolling(v, t);
            if (at != null) hits.add(under(v, at));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        float yaw = (float) Math.atan2(stage.target.pos.x - JX, stage.target.pos.z - JZ);
        float sway = sin(t * 0.2) * 0.1f;
        f.bone(juggler).at(JX, y, JZ).rotY(yaw).rotZ(sway);
        f.bone(nose).at(JX, y, JZ).rotY(yaw).rotZ(sway);
        for (Bone club : clubs) hide(f, club);
        hide(f, barrel);
        if (t == stage.warn() - 30) f.notice("Step, step, step... then jump!", 0xFFD040);
        for (int v = 0; v < volleys; v++) {
            for (int k = 0; k < each; k++) {
                int u = t - tossed(v, k);
                if (u == 0) {
                    aims[v][k] = heading(AIR);
                    replan();
                    f.sound("entity.snowball.throw", JX, 3, JZ, 3f, 0.6f + k * 0.15f);
                }
                if (aims[v][k] == null || u < 0 || u > AIR + 8) continue;
                Vector3f aim = aims[v][k];
                float p = clamp01(u / (float) AIR);
                float high = lerp(3.2f, 0.45f, p) + 4 * 3.5f * p * (1 - p);
                reveal(f, clubs[k]).at(lerp(JX, aim.x, p), high, lerp(JZ, aim.z, p)).rotX(u < AIR ? u * 0.55 : 1.5);
                if (u < AIR) mark(f, t, new Hit.Circle(aim.x, aim.z, wide, 0, 2));
                if (u == AIR) {
                    f.sound("block.note_block.xylophone", aim.x, 0, aim.z, 4f, 0.8f + k * 0.2f);
                    f.sound("block.bamboo_wood.hit", aim.x, 0, aim.z, 3f, 0.7f);
                    f.particle("CRIT", aim.x, 0.3f, aim.z, 24, wide * 0.6f);
                }
            }
            if (t == rolled(v)) {
                Vector3f aim = new Vector3f(stage.target.pos);
                for (int k = 0; k < 3; k++) {
                    aim = heading(Math.max(0, Math.round(((float) Math.hypot(aim.x - JX, aim.z - JZ) - 1.4f) / speed)));
                }
                Vector3f way = new Vector3f(aim.x - JX, 0, aim.z - JZ);
                if (way.lengthSquared() < 0.05f) way.set(0, 0, -1);
                ways[v] = way.normalize();
                replan();
                f.sound("block.wood.place", JX, 1, JZ, 4f, 0.5f);
            }
            Vector3f at = rolling(v, t);
            if (at != null) {
                double turn = Math.atan2(ways[v].x, ways[v].z);
                reveal(f, barrel).at(at.x, 0.42f, at.z).rotY(turn).rotX((t - rolled(v)) * speed / 0.4f);
                if (t % 3 == 0) {
                    f.particle("DUST_PLUME", at.x, 0.1f, at.z, 6, 1f);
                    mark(f, t, under(v, new Vector3f(ways[v]).mul(2.5f).add(at)));
                }
                if (t % 4 == 0) f.sound("block.bamboo_wood.hit", at.x, 0, at.z, 2f, 0.5f);
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
