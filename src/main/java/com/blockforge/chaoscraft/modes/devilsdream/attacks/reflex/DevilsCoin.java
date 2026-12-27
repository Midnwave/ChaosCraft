package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The floor is cut in two and the devil tosses for it. The face that lands says which side burns:
 * horns for the red posts, skull for the black. A coin that teeters may still turn over.
 */
final class DevilsCoin extends ReflexHunt {
    private Bone coin, horns, skull, rope;
    private Bone[] devils, deads;
    private boolean[] devil, teeter, yours;
    private float[] line;
    private int tosses, spin, settle, hold, cycle, first;
    private float yard;

    @Override
    protected void build() {
        tosses = count("tosses");
        spin = span(20, 14);
        yard = stage.option("yard");
        settle = 10;
        // Always long enough to cross the whole floor
        hold = Math.max(span(stage.option("hold-ticks"), 32), (int) Math.ceil((yard + 1) / 0.24f));
        cycle = spin + settle + hold + 14;
        first = Math.max(2, stage.warn() - spin - settle - hold);
        devil = new boolean[tosses];
        teeter = new boolean[tosses];
        yours = new boolean[tosses];
        line = new float[tosses];
        for (int i = 0; i < tosses; i++) {
            devil[i] = stage.random.nextBoolean();
            yours[i] = i == 0 || stage.random.nextInt(10) < 7;
            line[i] = stage.random.nextInt(8) * PI / 4;
        }
        for (int left = Math.min(count("teeters"), tosses), tries = 0; left > 0 && tries < 100; tries++) {
            int i = stage.random.nextInt(tosses);
            if (!teeter[i]) {
                teeter[i] = true;
                left--;
            }
        }
        coin = bone();
        disc(coin, "gold_block", 2.1f, 0.3f, 0, 4);
        ring(coin, "yellow_concrete", 2.0f, 20, 0.22f, 0.36f, 0);
        horns = bone();
        box(horns, "red_concrete", 0, 0.22f, 0.15f, 1.5f, 0.12f, 1.5f);
        for (int side = -1; side <= 1; side += 2) {
            beam(horns, "red_concrete", side * 0.55f, 0.24f, -0.5f, side * 1.4f, 0.24f, -1.35f, 0.34f);
            box(horns, "glowstone", side * 0.36f, 0.3f, -0.1f, 0.34f, 0.1f, 0.26f);
        }
        box(horns, "black_concrete", 0, 0.3f, 0.55f, 0.85f, 0.1f, 0.18f);
        skull = bone();
        box(skull, "bone_block", 0, -0.22f, -0.15f, 1.7f, 0.12f, 1.4f);
        box(skull, "bone_block", 0, -0.22f, 0.8f, 1.1f, 0.12f, 0.6f);
        for (int side = -1; side <= 1; side += 2) {
            box(skull, "black_concrete", side * 0.42f, -0.3f, -0.15f, 0.48f, 0.1f, 0.46f);
        }
        box(skull, "black_concrete", 0, -0.3f, 0.3f, 0.2f, 0.1f, 0.26f);
        rope = bone();
        box(rope, "gold_block", 0, 0.04f, 0, yard * 2, 0.08f, 0.25f);
        devils = bones(5);
        deads = bones(5);
        for (int i = 0; i < 5; i++) {
            box(devils[i], "nether_wart_block", 0, 0.9f, 0, 0.4f, 1.8f, 0.4f);
            box(devils[i], "redstone_block", 0, 2.0f, 0, 0.6f, 0.45f, 0.6f);
            box(deads[i], "polished_blackstone", 0, 0.9f, 0, 0.4f, 1.8f, 0.4f);
            box(deads[i], "bone_block", 0, 2.0f, 0, 0.55f, 0.55f, 0.55f);
        }
        hold(Fence.circle(0, 0, yard));
    }

    @Override
    public int duration() {
        return first + tosses * cycle + 10;
    }

    @Override
    protected int lead() {
        return 40;
    }

    private Hit.Rect half(int i, boolean devilSide) {
        // A touch past the edge, so there is no dry rim to lurk on
        float deep = (yard + 1) / 2, way = devilSide ? deep : -deep;
        return new Hit.Rect(sin(line[i]) * way, cos(line[i]) * way, yard + 1, deep, line[i], -1, 4);
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(tosses - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        float a = line[i];
        int decided = spin + settle, burns = decided + hold;
        if (into == spin - 6) {
            // While the coin still blurs, the devil sees which side you are making for
            Actor prey = victim(i);
            float over = sin(a) * (prey.pos.x + prey.velocity.x * 10) + cos(a) * (prey.pos.z + prey.velocity.z * 10);
            if (Math.abs(over) > 0.3f) devil[i] = over > 0 == yours[i];
        }
        if (into == decided) {
            threats.addUnmarked(half(i, devil[i]), t + hold, 4);
            f.sound("block.bell.use", 0, 4, 0, 4, devil[i] ? 0.7f : 1.3f);
        }
        if (into >= decided && into < burns) outline(t, f, half(i, devil[i]), devil[i] ? 0xFF3020 : 0x705070);

        boolean showing = teeter[i] && into < decided ? !devil[i] : devil[i];
        float y = 3.2f;
        double turn = showing ? 0 : PI;
        double wobble = 0;
        if (into < spin) {
            float u = clamp01(into / (float) spin);
            y = 3.2f + sin(u * PI) * 5;
            turn = turn + (1 - u) * PI * 7;
            if (into >= 0 && into % 4 == 0) f.sound("block.note_block.chime", 0, y, 0, 3, 1.4f + u * 0.5f);
        } else if (teeter[i]) {
            if (into < decided - 4) wobble = sin(into * 0.9f) * 0.25f;
            else if (into < decided) turn = showing ? PI * (into - decided + 4) / 4 : PI - PI * (into - decided + 4) / 4;
            if (into == decided - 4) f.sound("block.anvil.land", 0, 3, 0, 3, 2);
        }
        if (into == spin) f.sound("block.anvil.land", 0, 3, 0, 4, 1.5f);
        float rise = -6 * (1 - smooth(t / 14f));
        for (Bone piece : new Bone[]{coin, horns, skull}) {
            put(f, piece, 0, y + rise, 0).rotX(turn - 0.45).rotZ(wobble);
        }
        put(f, rope, 0, rise, 0).rotY(a);
        float nx = sin(a), nz = cos(a);
        for (int k = 0; k < 5; k++) {
            float across = (k - 2) * 2.4f;
            float far = (float) Math.sqrt(Math.max(1, (yard + 0.6f) * (yard + 0.6f) - across * across));
            put(f, devils[k], nx * far + nz * across, rise, nz * far - nx * across);
            put(f, deads[k], -nx * far + nz * across, rise, -nz * far - nx * across);
        }
        if (into >= burns && into < burns + 8) {
            float way = devil[i] ? 1 : -1;
            for (int k = 0; k < 24; k++) {
                float across = (k % 6 - 2.5f) * yard / 3.2f, out = 0.8f + (k / 6) * (yard - 1.5f) / 3;
                f.particle("FLAME", nx * out * way + nz * across, 0.3f, nz * out * way - nx * across, 7, 0.6f);
            }
            if (into == burns) {
                f.sound("entity.blaze.shoot", nx * 3 * way, 1, nz * 3 * way, 5, 0.6f);
                f.sound("entity.generic.explode", nx * 3 * way, 1, nz * 3 * way, 3, 1.3f);
            }
        }
        if (t == 4) f.notice("Horns burn the red posts' side, the skull the black", 0xFFD040);
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
