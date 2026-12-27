package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Death's-head moths come at your face out of the dark. Swat the pale ones before they burst on you; the
 * red ones must not be touched, so sneak and let them pass over.
 */
final class MothSwat extends ReflexHunt {
    private static final float FROM = 9;

    private Bone[] bodies, lefts, rights;
    private boolean[] red, swatted;
    private float[] angle;
    private float[][] at, path;
    private int moths, flight, gap, window, first;

    @Override
    protected void build() {
        moths = count("moths");
        flight = span(stage.option("flight-ticks"), 22);
        gap = span(stage.option("gap-ticks"), 18);
        window = Math.min(12, (int) Math.floor(flight * 0.45f));
        first = Math.max(2, stage.warn() - flight + 8);
        red = new boolean[moths];
        swatted = new boolean[moths];
        angle = new float[moths];
        at = new float[moths][];
        path = new float[moths][];
        for (int left = Math.min(count("red"), moths / 2), tries = 0; left > 0 && tries < 200; tries++) {
            int i = 1 + stage.random.nextInt(moths - 1);
            if (!red[i]) {
                red[i] = true;
                left--;
            }
        }
        for (int i = 0; i < moths; i++) angle[i] = roll(0, TAU);
        bodies = bones(8);
        lefts = bones(8);
        rights = bones(8);
        for (int i = 0; i < 8; i++) {
            boolean hot = i >= 4;
            String wing = hot ? "red_wool" : "white_wool";
            box(bodies[i], "brown_wool", 0, 0, 0, 0.3f, 0.3f, 0.75f);
            box(bodies[i], "bone_block", 0, 0.18f, 0.12f, 0.26f, 0.08f, 0.26f);
            for (int side = -1; side <= 1; side += 2) {
                box(bodies[i], hot ? "shroomlight" : "sea_lantern", side * 0.12f, 0.06f, 0.4f, 0.1f, 0.1f, 0.1f);
                beam(bodies[i], "black_wool", side * 0.08f, 0.1f, 0.4f, side * 0.32f, 0.35f, 0.7f, 0.05f);
                Bone b = side < 0 ? lefts[i] : rights[i];
                box(b, wing, side * 0.55f, 0, 0.12f, 1.0f, 0.06f, 0.55f);
                box(b, hot ? "black_wool" : "light_gray_wool", side * 0.45f, 0, -0.32f, 0.7f, 0.05f, 0.4f);
                box(b, hot ? "black_concrete" : "gray_concrete", side * 0.7f, 0.04f, 0.12f, 0.24f, 0.02f, 0.24f);
            }
        }
    }

    private int born(int i) {
        return first + i * gap;
    }

    @Override
    public int duration() {
        return born(moths - 1) + flight * 2 + 14;
    }

    @Override
    protected List<Hit> live(int t) {
        List<Hit> out = new ArrayList<>();
        for (int i = 0; i < moths; i++) {
            int since = t - born(i);
            if (!red[i] && !swatted[i] && at[i] != null && since >= flight && since < flight + 2) {
                out.add(new Hit.Circle(at[i][0], at[i][1], 1.6f, -1, 3));
            }
        }
        return out;
    }

    /** A red moth's straight line, booked as it sets off so there is time to see it coming. */
    private void send(int i, int t) {
        Actor prey = victim(i);
        float[] aim = {prey.pos.x + prey.velocity.x * flight * 0.5f, prey.pos.z + prey.velocity.z * flight * 0.5f};
        float fx = aim[0] + sin(angle[i]) * FROM, fz = aim[1] + cos(angle[i]) * FROM;
        float speed = FROM / flight;
        path[i] = new float[]{fx, fz, -sin(angle[i]) * speed, -cos(angle[i]) * speed};
        for (int k = 0; k < flight * 2; k++) {
            float x = fx + path[i][2] * (k + 0.5f), z = fz + path[i][3] * (k + 0.5f);
            threats.addUnmarked(new Hit.Rect(x, z, 0.8f, speed / 2 + 0.35f, angle[i], NECK, 2.6f), t + k + 1, 1);
        }
    }

    @Override
    protected void step(int t, Frame f) {
        for (int i = 0; i < 8; i++) hide(f, bodies[i], lefts[i], rights[i]);
        int[] used = new int[2];
        for (int i = 0; i < moths; i++) {
            int since = t - born(i);
            if (since < 0) continue;
            if (since == 0) {
                if (red[i]) send(i, t);
                Actor prey = victim(i);
                f.sound(red[i] ? "entity.phantom.swoop" : "entity.bat.ambient", prey.pos.x + sin(angle[i]) * 5, 2,
                        prey.pos.z + cos(angle[i]) * 5, 5, red[i] ? 1.4f : 1.2f);
            }
            float x, z, y;
            if (red[i]) {
                if (since >= flight * 2) continue;
                x = path[i][0] + path[i][2] * since;
                z = path[i][1] + path[i][3] * since;
                y = 2.0f;
            } else {
                if (swatted[i] || since > flight + 1) continue;
                Actor prey = victim(i);
                // It homes on you until the last moment, then bursts where it has got to
                if (since <= flight - 3) {
                    float left = 1 - since / (float) flight;
                    float side = sin(since * 0.45f + i) * left * 1.4f;
                    at[i] = new float[]{prey.pos.x + sin(angle[i]) * FROM * left + cos(angle[i]) * side,
                            prey.pos.z + cos(angle[i]) * FROM * left - sin(angle[i]) * side};
                }
                x = at[i][0];
                z = at[i][1];
                y = 1.7f + sin(since * 0.7f) * 0.15f;
                if (since >= flight - window && since < flight) f.target("moth" + i, x, y, z, 1.0f);
                if (since == flight - window) f.sound("block.note_block.bell", x, y, z, 4, 1.8f);
                if (since >= flight - window && since < flight && t % 2 == 0) f.dust(0xFFFFFF, x, y, z, 5, 0.5f, 1.0f);
                if (since == flight) {
                    f.sound("entity.generic.explode", x, 1, z, 3, 1.6f);
                    f.particle("EXPLOSION", x, 1.2f, z, 3, 0.6f);
                    f.dust(0x808060, x, 1.2f, z, 30, 1.2f, 1.8f);
                }
            }
            int kind = red[i] ? 1 : 0;
            if (used[kind] >= 4) continue;
            int slot = kind * 4 + used[kind]++;
            float facing = red[i] ? bearing(0, 0, path[i][2], path[i][3]) : bearing(x, z, victim(i).pos.x, victim(i).pos.z);
            float flap = sin(t * 1.6f + i) * 0.7f;
            float grow = smooth(since / 6f) * 1.15f;
            show(f, bodies[slot], x, y, z).rotY(facing).scale(grow);
            show(f, lefts[slot], x, y, z).rotY(facing).rotZ(flap).scale(grow);
            show(f, rights[slot], x, y, z).rotY(facing).rotZ(-flap).scale(grow);
            if (red[i] && t % 2 == 0) f.dust(0xE02020, x, y, z, 4, 0.4f, 1.2f);
        }
        if (t == 4) f.notice("Swat the pale moths. Sneak under the red", 0xF0F0D0);
    }

    private static Frame.State show(Frame f, Bone bone, float x, float y, float z) {
        Frame.State state = f.bone(bone).at(x, y, z);
        state.visible = true;
        return state;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < moths; i++) {
            if (!red[i] && id.equals("moth" + i)) swatted[i] = true;
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = Coach.NONE;
        for (int i = 0; i < moths; i++) {
            int since = t - born(i);
            if (red[i] || swatted[i] || at[i] == null || since < flight - window || since >= flight) continue;
            coach = coach.lookingAt(at[i][0], at[i][1]).striking("moth" + i).saying("Swat it");
            break;
        }
        return reflexes(t, me, coach);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
