package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyZone;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The lesson on difficulty: a big dial runs the foam cannons from Easy to Normal to Hard. Get through a
 * harder setting untouched for a star, or punch the dial back to Easy and give the stars up.
 */
class DifficultyDial extends ToyZone {
    private static final float YARD = 9f;
    private static final String[] LEVELS = {"Easy", "Normal", "Hard"};
    private static final int REST = 30;

    private Bone dial, needle;
    private Bone[] cannons;
    private int volleys, period;
    private float[][] aim;
    private boolean down;
    private final List<Set<UUID>> touched = new ArrayList<>();

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        volleys = Math.round(stage.option("volleys"));
        period = Math.max(46, Math.round(stage.option("volley-ticks") / stage.speed()));
        aim = new float[3 * volleys][];
        for (int i = 0; i < 3; i++) touched.add(new HashSet<>());
        dial = bone();
        for (int k = 0; k < 4; k++) {
            dial.add(School.box("white_concrete", 0, 2.4f, 0.25f, 2.9f, 2.9f, 0.16f).rotZ(Math.PI / 8 * k));
        }
        String[] tints = {"lime_concrete", "yellow_concrete", "red_concrete"};
        for (int k = 0; k < 3; k++) {
            double a = (k - 1) * 0.9;
            dial.add(School.box(tints[k], sin(a) * 1.15f, 2.4f + cos(a) * 1.15f, 0.12f, 0.8f, 0.4f, 0.12f).rotZ(-a));
        }
        dial.add(School.box("stripped_oak_log", 0, 0.55f, 0.3f, 0.6f, 1.1f, 0.4f));
        needle = bone();
        needle.add(School.box("black_concrete", 0, 0.55f, 0, 0.16f, 1.1f, 0.1f));
        needle.add(School.box("iron_block", 0, 0, 0, 0.35f, 0.35f, 0.14f));
        cannons = new Bone[4];
        for (int i = 0; i < 4; i++) {
            cannons[i] = bone();
            cannons[i].add(School.box("polished_blackstone", 0, 0.5f, 0, 1.3f, 1.0f, 1.3f));
            cannons[i].add(School.box(School.MATS[i], 0, 1.3f, -0.6f, 0.9f, 0.9f, 1.8f));
            cannons[i].add(School.box("black_concrete", 0, 1.3f, -1.55f, 0.65f, 0.65f, 0.14f));
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** The tick the foam of volley v flies. */
    private int fires(int v) {
        return stage.warn() + 16 + v * period + v / volleys * REST;
    }

    @Override
    public int duration() {
        return fires(3 * volleys - 1) + 56;
    }

    private int level(int v) {
        return down ? 0 : v / volleys;
    }

    /** The lines volley v fires along: along z through its x, and for harder settings along x too. */
    private List<Hit> lines(int v) {
        float[] at = aim[v];
        float width = Math.max(1.4f, Math.min(2.4f, 1.8f * stage.size()));
        List<Hit> hits = new ArrayList<>();
        int level = level(v);
        boolean alongZ = level > 0 || v % 2 == 0;
        if (alongZ) hits.add(new Hit.Lane(at[0], -YARD, at[0], YARD, width, 0, 2.6f));
        if (level > 0 || v % 2 == 1) hits.add(new Hit.Lane(-YARD, at[1], YARD, at[1], width, 0, 2.6f));
        return hits;
    }

    /** How wide the ripple of volley v is on tick t, or -1 when there is none. */
    private float ripple(int v, int t) {
        float radius = 0.5f + (t - fires(v) - 14) * 0.55f;
        return level(v) == 2 && t - fires(v) >= 14 && radius <= 11 ? radius : -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int v = 0; v < aim.length; v++) {
            if (aim[v] == null) continue;
            int since = t - fires(v);
            if (since >= 0 && since < 4) hits.addAll(lines(v));
            // On Hard a ripple follows, to be hopped
            float radius = ripple(v, t);
            if (radius >= 0) hits.add(new Hit.Ring(0, 0, radius, 0.5f, 0, 0.5f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals("dial") && !down) {
            down = true;
            replan();
        }
    }

    @Override
    protected void show(int t, Frame f) {
        float sink = sunk(t);
        for (int v = 0; v < aim.length; v++) {
            if (t == fires(v) - 42) {
                Vector3f at = ahead(stage.target, 12, fence(t));
                aim[v] = new float[]{at.x, at.z};
                replan();
            }
            if (v % volleys == 0 && t == fires(v) - 40) {
                String name = LEVELS[level(v)];
                f.notice("Difficulty: " + name, level(v) == 0 ? 0x60E060 : level(v) == 1 ? 0xFFE030 : 0xFF5040);
                f.sound("block.note_block.bell", 0, 3, 8, 4f, 0.8f + level(v) * 0.3f);
            }
        }
        int current = 0;
        while (current < aim.length - 1 && t > fires(current) + 4) current++;
        f.bone(dial).at(0, -sink, 8.6f);
        double turn = down ? 0.9 : (1 - level(current)) * 0.9;
        f.bone(needle).at(0, 2.4f - sink, 8.45f).rotZ(turn + sin(t * 0.3) * 0.04);

        // The cannons roll to the end of each line they are about to fire down
        float[][] park = {{0, -10.5f}, {-10.5f, 0}, {0, 10.5f}, {10.5f, 0}};
        for (int i = 0; i < 4; i++) {
            float x = park[i][0];
            float z = park[i][1];
            if (aim[current] != null) {
                if (i % 2 == 0) x = aim[current][0];
                else z = aim[current][1];
            }
            float yaw = (float) (i == 0 ? Math.PI : i == 1 ? -Math.PI / 2 : i == 2 ? 0 : Math.PI / 2);
            f.bone(cannons[i]).at(x, -sink, z).rotY(yaw);
        }
        for (int v = 0; v < aim.length; v++) {
            float radius = ripple(v, t);
            if (radius >= 0 && aim[v] != null) {
                for (int k = 0; k < 56; k++) {
                    double a = Math.PI * 2 * k / 56;
                    f.dust(0xFF8040, sin(a) * radius, 0.25f, cos(a) * radius, 1, 0, 1.6f);
                }
            }
            if (aim[v] == null || t < fires(v) || t >= fires(v) + 4) continue;
            for (Hit hit : lines(v)) {
                Hit.Lane lane = (Hit.Lane) hit;
                for (int k = 0; k <= 8; k++) {
                    float u = k / 8f;
                    f.particle("CLOUD", lerp(lane.x1(), lane.x2(), u), 1, lerp(lane.z1(), lane.z2(), u), 5, 0.5f);
                }
                if (t == fires(v)) f.sound("entity.generic.explode", lane.x1(), 1, lane.z1(), 2f, 1.8f);
            }
        }
        // Punch the dial in the lull before a harder setting to turn it back
        int next = current / volleys * volleys;
        boolean lull = current % volleys == 0 && current > 0 && t < fires(next) - 6;
        if (lull && !down) {
            f.target("dial", 0, 2.4f, 8.2f, 1.1f);
            if (t % 8 == 0) f.particle("ANGRY_VILLAGER", 0, 4.2f, 8.2f, 2, 0.5f);
        }
        for (Hit hit : at(t)) {
            for (Actor actor : stage.actors) {
                if (HitMath.touches(hit, null, actor, List.of())) touched.get(current / volleys).add(actor.id);
            }
        }
        for (int l = 1; l < 3; l++) {
            if (t != fires(l * volleys + volleys - 1) + 34 || down) continue;
            for (Actor actor : stage.actors) {
                if (!touched.get(l).contains(actor.id)) LessonJob.star(f, actor);
            }
        }
        if (t == duration() - 20) {
            f.notice(down ? "Done, on Easy" : "Done, all the way to Hard", 0x80FF80);
        }
        cheer(t, f);
    }
}
