package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A row of swinging blades comes down the corridor at you, each on its own beat. Read where the next one
 * will be when it reaches you, and be on the other side.
 */
final class PendulumRow extends ReflexHunt {
    private static final float HALF = 3.9f, DEEP = 6, PIVOT = 9, APART = 5, AWAY = 8;

    private Bone[] blades, arms, shadows, pivots;
    private int waves, count, period, first;
    private float amplitude, speed, halfWide;
    private float[] phase;
    private float from;
    private int wave = -1, launched;

    @Override
    protected void build() {
        waves = count("waves");
        count = count("blades");
        amplitude = stage.option("swing");
        speed = stage.option("row-speed") * pace();
        halfWide = Math.max(1, big());
        period = (int) Math.ceil((AWAY + APART * count + DEEP + 2) / speed);
        first = Math.max(2, stage.warn() - 20);
        phase = new float[count];
        blades = bones(count);
        arms = bones(count);
        shadows = bones(count);
        pivots = bones(count);
        for (int i = 0; i < count; i++) {
            box(blades[i], "iron_block", 0, 0, 0, halfWide * 2, 0.55f, 0.16f);
            box(blades[i], "iron_block", 0, -0.45f, 0, halfWide * 1.4f, 0.4f, 0.12f);
            box(blades[i], "iron_block", 0, -0.8f, 0, halfWide * 0.7f, 0.3f, 0.1f);
            box(blades[i], "redstone_block", 0, -0.98f, 0, halfWide * 0.5f, 0.08f, 0.11f);
            box(blades[i], "gold_block", 0, 0.45f, 0, 0.5f, 0.4f, 0.3f);
            box(arms[i], "polished_blackstone", 0, 0, 0, 0.18f, 0.18f, 1);
            box(shadows[i], "black_concrete", 0, 0.02f, 0, halfWide * 2, 0.04f, 0.5f);
            box(pivots[i], "dark_oak_log", 0, PIVOT + 0.2f, 0, HALF * 2 + 2.4f, 0.4f, 0.4f);
            for (int side = -1; side <= 1; side += 2) {
                box(pivots[i], "dark_oak_log", side * (HALF + 1.2f), PIVOT / 2, 0, 0.35f, PIVOT, 0.35f);
            }
        }
        hold(Fence.box(0, 0, HALF, DEEP));
    }

    @Override
    public int duration() {
        return first + waves * period + 10;
    }

    private float bladeX(int i, int since) {
        return amplitude * sin(TAU / 44 * since + phase[i]);
    }

    private float bladeZ(int i, int since) {
        return from + APART * i - speed * since;
    }

    @Override
    protected List<Hit> live(int t) {
        if (wave < 0) return List.of();
        int since = t - launched;
        List<Hit> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float z = bladeZ(i, since);
            if (z > DEEP + 1 || z < -DEEP - 1) continue;
            out.add(new Hit.Rect(bladeX(i, since), z, halfWide, speed / 2 + 0.2f, 0, -1, 3));
        }
        return out;
    }

    private void launch(int t, int n) {
        wave = n;
        launched = t;
        Actor prey = victim(n);
        from = prey.pos.z + AWAY;
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < count; i++) {
            // Each blade is timed to be roughly where you will be when it gets to you
            float start = from + APART * i, vz = prey.velocity.z;
            float ticks = speed + vz > 0.02f ? (start - prey.pos.z) / (speed + vz) : 1000;
            if (Math.abs(prey.pos.z + vz * ticks) > DEEP) ticks = (start - (vz > 0 ? DEEP : -DEEP)) / speed;
            float x = prey.pos.x + prey.velocity.x * ticks + roll(-0.4f, 0.4f);
            // Every other one covers the place you would dodge to, a side at a time
            if (i % 2 == 1) {
                x = side * roll(1.9f, 2.7f);
                side = -side;
            }
            float at = (float) Math.asin(Math.max(-1, Math.min(1, x / amplitude)));
            if (stage.random.nextBoolean()) at = PI - at;
            phase[i] = at - TAU / 44 * ticks;
        }
    }

    @Override
    protected void step(int t, Frame f) {
        if (t >= first && (t - first) % period == 0 && (t - first) / period < waves) {
            launch(t, (t - first) / period);
            f.sound("block.anvil.place", 0, 6, from, 4, 0.6f);
        }
        if (wave < 0) {
            hide(f, blades);
            hide(f, arms);
            hide(f, shadows);
            hide(f, pivots);
            return;
        }
        int since = t - launched;
        float arm = PIVOT - 1.4f;
        for (int i = 0; i < count; i++) {
            float z = bladeZ(i, since);
            float x = bladeX(i, since);
            float lean = x / arm;
            float y = PIVOT - arm * (float) Math.sqrt(Math.max(0.2, 1 - lean * lean));
            boolean there = z > -DEEP - 2 && since >= 0 && t < first + waves * period;
            float grow = smooth(since / 8f);
            Frame.State blade = put(f, blades[i], x, y + 0.2f, z).rotZ(Math.asin(Math.max(-0.9f, Math.min(0.9f, lean))))
                    .scale(grow);
            Frame.State rod = stretch(f, arms[i], 0, PIVOT, z, x, y + 0.6f, z);
            Frame.State shade = put(f, shadows[i], x, 0, z);
            Frame.State gate = put(f, pivots[i], 0, -PIVOT * (1 - grow), z);
            if (!there) {
                blade.hide();
                rod.hide();
                shade.hide();
                gate.hide();
                continue;
            }
            if (bladeX(i, since - 1) * x <= 0 && Math.abs(z) < 8) f.sound("entity.player.attack.sweep", x, 1, z, 2, 0.5f);
            if (t % 3 == 0 && Math.abs(z) < DEEP + 2) f.particle("CRIT", x, 0.8f, z, 3, 0.4f);
        }
        if (t == 4) f.notice("Pass each blade on its far side", 0xE0E0E0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (wave < 0 || t >= first + waves * period) return Coach.NONE;
        // Only side to side matters: find the spot to be at now that stays clear longest
        float cell = 0.25f;
        int cells = (int) (HALF * 2 / cell) + 1, far = 44;
        int[] lasts = new int[cells];
        for (int k = far - 1; k >= 0; k--) {
            List<Hit.Rect> near = new ArrayList<>(2);
            for (Hit hit : live(t + k)) {
                if (hit instanceof Hit.Rect r && Math.abs(r.z() - me.pos.z) <= r.halfZ() + Actor.RADIUS) near.add(r);
            }
            int[] now = new int[cells];
            for (int c = 0; c < cells; c++) {
                float spot = c * cell - HALF;
                boolean clear = true;
                for (Hit.Rect r : near) clear &= Math.abs(spot - r.x()) > r.halfX() + Actor.RADIUS;
                if (!clear) continue;
                int best = lasts[c];
                if (c > 0) best = Math.max(best, lasts[c - 1]);
                if (c < cells - 1) best = Math.max(best, lasts[c + 1]);
                now[c] = 1 + best;
            }
            lasts = now;
        }
        float to = me.pos.x;
        int most = -1;
        for (int c = 0; c < cells; c++) {
            float x = c * cell - HALF;
            if (Math.abs(x - me.pos.x) > 0.27f) continue;
            if (lasts[c] > most || lasts[c] == most && Math.abs(x - me.pos.x) < Math.abs(to - me.pos.x)) {
                most = lasts[c];
                to = x;
            }
        }
        return Coach.run(to, me.pos.z, "Be where the blade is not");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
