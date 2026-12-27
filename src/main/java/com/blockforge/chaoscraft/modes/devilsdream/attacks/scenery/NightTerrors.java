package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The ceiling is gone and what is up there comes down in flocks. Each shadow on the floor shows a path:
 * a blue one skims your ankles, a pink one takes your head off, a red one is a dive nothing gets under.
 */
final class NightTerrors extends NightHunt {
    private static final float SPAN = 14;
    private static final float SPEED = 0.75f;
    private static final int SKIM = 0, SWOOP = 1, DIVE = 2;

    private record Flight(float x, float z, float dx, float dz, int kind, int starts, int number) {}

    private final List<Flight> flights = new ArrayList<>();
    private Bone[] posts, torn;
    private int waves, flock, gap, first, sent;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        flock = Math.round(stage.option("flock"));
        gap = Math.max(26, ticks(stage.option("gap-ticks")));
        first = Math.max(2, stage.warn() - lead());
        posts = bones(4);
        for (Bone post : posts) {
            box(post, "stripped_dark_oak_log", 0, 4, 0, 0.8f, 8, 0.8f);
            box(post, "gold_block", 0, 8.3f, 0, 1.1f, 0.5f, 1.1f);
            box(post, "purple_wool", 0, 6.0f, 0.5f, 0.3f, 3.6f, 1.4f);
        }
        torn = bones(10);
        for (Bone plank : torn) {
            box(plank, "dark_oak_planks", 0, 0, 0, 3.4f, 0.25f, 0.9f);
            box(plank, "stripped_dark_oak_log", 1.9f, 0, 0.2f, 0.7f, 0.2f, 0.3f);
        }
        hold(Fence.circle(0, 0, 11));
    }

    private int starts(int wave) {
        return first + wave * gap;
    }

    @Override
    public int duration() {
        return starts(waves - 1) + lead() + flock * 5 + 80;
    }

    private void send(int wave) {
        for (int i = 0; i < flock; i++) {
            Actor prey = victim(wave + i);
            double a = roll(0, TAU);
            float dx = sin(a), dz = cos(a);
            float qx = prey.pos.x, qz = prey.pos.z;
            // The first of a flock comes for you; the others shut the ways out
            if (i >= stage.actors.size()) {
                float off = (i % 2 == 0 ? 1 : -1) * roll(2.5f, 5);
                qx += dz * off;
                qz -= dx * off;
            }
            int kind = i == 0 ? wave % 3 : stage.random.nextInt(3);
            Flight flight = new Flight(qx - dx * SPAN, qz - dz * SPAN, dx, dz, kind, starts(wave) + lead() + i * 5,
                    sent++);
            flights.add(flight);
            float low = kind == SWOOP ? 1.55f : -1;
            float top = kind == SKIM ? 0.7f : 3;
            float width = kind == DIVE ? 1.8f : 1.3f;
            for (int k = 0; k <= (int) (SPAN * 2 / SPEED); k++) {
                float x = flight.x + dx * k * SPEED, z = flight.z + dz * k * SPEED;
                threats.addUnmarked(new Hit.Lane(x - dx * 0.9f, z - dz * 0.9f, x + dx * 0.9f, z + dz * 0.9f, width,
                        low, top), flight.starts + k, 1);
            }
        }
    }

    @Override
    protected void run(int t, Frame f) {
        for (int wave = 0; wave < waves; wave++) {
            if (t == starts(wave)) {
                send(wave);
                f.sound("entity.phantom.ambient", 0, 8, 0, 5, 0.5f);
            }
        }
        float rise = smooth(t / 24f);
        float away = smooth((t - duration() + 24) / 20f);
        for (int i = 0; i < posts.length; i++) {
            float[] at = polar(PI / 4 + PI / 2 * i, 13);
            put(f, posts[i], at[0], -9 * (1 - rise) - 9 * away, at[1]).rotY(PI / 4 + PI / 2 * i);
        }
        // The broken ceiling turning overhead
        for (int i = 0; i < torn.length; i++) {
            float[] at = polar(TAU * i / torn.length + t * 0.012, 6 + (i % 3) * 2.5f);
            put(f, torn[i], at[0], 9 + (i % 4) * 0.8f + 10 * (1 - rise) + 10 * away, at[1])
                    .rotY(i + t * 0.02).rotZ(sin(t * 0.05f + i) * 0.4f);
        }
        for (int i = 0; i < 8; i++) {
            float[] at = polar(-TAU * i / 8 - t * 0.05, 9.5f);
            f.prop("bat" + i, "mob:bat", at[0], 6 + sin(t * 0.2f + i) * 0.8f, at[1],
                    (float) Math.toDegrees(TAU * i / 8 + t * 0.05) + 90, 1.2f);
        }
        if (t % 3 == 0) {
            float[] cloud = polar(t * 0.5, 2 + (t % 27) / 3f);
            f.particle("LARGE_SMOKE", cloud[0], 8, cloud[1], 14, 2);
            f.particle("REVERSE_PORTAL", cloud[0], 6, cloud[1], 8, 1.5f);
        }

        flights.removeIf(flight -> t > flight.starts + (int) (SPAN * 2 / SPEED) + 2);
        int warned = 0;
        for (Flight flight : flights) {
            int since = t - flight.starts;
            float low = flight.kind == SKIM ? 0.4f : flight.kind == SWOOP ? 2.0f : 1.2f;
            int colour = flight.kind == SKIM ? 0x40A0FF : flight.kind == SWOOP ? 0xFF60C0 : 0xFF2020;
            if (since < 0) {
                if (t % 4 == 0 && since > -lead() && warned++ < 30) {
                    f.warn(new Hit.Lane(flight.x, flight.z, flight.x + flight.dx * SPAN * 2,
                            flight.z + flight.dz * SPAN * 2, flight.kind == DIVE ? 1.8f : 1.3f, 0, 3), colour);
                }
                // It gathers itself up at the edge of the room
                float y = low + 6 * clamp01(-since / (float) lead());
                f.prop("terror" + flight.number % 24, "mob:phantom", flight.x + flight.dx * 2, y,
                        flight.z + flight.dz * 2, yaw(flight), 1.4f);
                continue;
            }
            float s = since * SPEED;
            float x = flight.x + flight.dx * s, z = flight.z + flight.dz * s;
            f.prop("terror" + flight.number % 24, "mob:phantom", x, low, z, yaw(flight), flight.kind == DIVE ? 2.2f : 1.4f);
            f.dust(colour, x, low, z, 5, 0.3f, 1.4f);
            f.particle("SMOKE", x - flight.dx, low, z - flight.dz, 3, 0.2f);
            if (since == 0) f.sound("entity.phantom.swoop", x, low, z, 4, flight.kind == DIVE ? 0.6f : 1.2f);
        }
        if (t == 4) f.notice("Blue: jump. Pink: sneak. Red: move", 0xC0A0FF);
    }

    private static float yaw(Flight flight) {
        return (float) Math.toDegrees(Math.atan2(-flight.dx, flight.dz));
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
