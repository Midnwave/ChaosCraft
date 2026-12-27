package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The prow of a drowned ship hurls its anchor at you, then drags the chain sideways across the floor.
 * Get out from under the anchor, then hop the chain as it sweeps through.
 */
final class DrownedAnchor extends ZoneScript {
    private static final float SHIP = 12.5f, HEAD = 2.3f;
    private static final int PAUSE = 16, SWEEP = 34, REEL = 16;
    private static final int LINKS = 14;

    private static final class Cast {
        int lock, lands;
        float angle, reach, way;
        boolean aimed;
    }

    private final List<Cast> casts = new ArrayList<>();
    private Bone ship, anchor;
    private final Bone[] links = new Bone[LINKS];
    private int flight;

    @Override
    protected void build() {
        int count = Math.round(stage.option("throws"));
        flight = Math.max(24, Math.round(stage.option("flight-ticks") / stage.speed()));
        int length = flight + PAUSE + SWEEP + REEL + 12;
        for (int i = 0; i < count; i++) {
            Cast cast = new Cast();
            cast.lock = 6 + i * length;
            cast.lands = cast.lock + Math.max(flight, stage.warn() - 6);
            cast.way = stage.random.nextBoolean() ? 1 : -1;
            casts.add(cast);
        }
        float s = stage.size();
        ship = bone();
        for (int i = 0; i < 7; i++) {
            float y = 0.4f + i * 0.55f, wide = (1.2f + i * 0.55f) * s, deep = 1.2f + i * 0.25f;
            ship.add(box(i % 2 == 0 ? "dark_oak_planks" : "spruce_planks", 0, y, 0.2f + i * 0.1f, wide, 0.55f, deep));
        }
        beam(ship, "stripped_dark_oak_log", 0, 3.6f, -0.6f, 0, 5.6f, -2.8f, 0.35f);
        beam(ship, "stripped_dark_oak_log", 0, 3.8f, 0.8f, 0, 9, 0.8f, 0.4f);
        ship.add(box("cyan_stained_glass", 0, 7.2f, 1f, 3.2f * s, 2.4f, 0.12f));
        ship.add(box("sea_lantern", -1.5f * s, 4.2f, -0.4f, 0.4f, 0.4f, 0.4f));
        ship.add(box("sea_lantern", 1.5f * s, 4.2f, -0.4f, 0.4f, 0.4f, 0.4f));
        for (int i = 0; i < 6; i++) {
            ship.add(box("prismarine", (i - 2.5f) * 0.7f * s, 0.3f + (i % 3) * 0.3f, -0.75f, 0.4f, 0.4f, 0.3f).rotZ(i));
        }
        anchor = bone();
        anchor.add(box("waxed_oxidized_copper", 0, 1.6f, 0, 0.45f * s, 3f * s, 0.45f * s));
        anchor.add(box("iron_block", 0, 2.6f * s, 0, 2.2f * s, 0.3f, 0.3f));
        for (int side = -1; side <= 1; side += 2) {
            beam(anchor, "waxed_oxidized_copper", 0, 0.3f, 0, side * 1.1f * s, 0.55f, 0, 0.45f);
            beam(anchor, "waxed_oxidized_copper", side * 1.1f * s, 0.55f, 0, side * 1.6f * s, 1.3f, 0, 0.4f);
            anchor.add(box("iron_block", side * 1.65f * s, 1.45f, 0, 0.6f, 0.35f, 0.5f).rotZ(side * 0.7));
        }
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8;
            anchor.add(box("iron_block", sin(a) * 0.45f, 3.4f * s + cos(a) * 0.45f, 0, 0.42f, 0.2f, 0.25f).rotZ(-a));
        }
        for (int i = 0; i < LINKS; i++) links[i] = link(bone(), i % 2 == 0 ? "iron_block" : "polished_blackstone", 0.3f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    public int duration() {
        return casts.getLast().lands + PAUSE + SWEEP + REEL + 12;
    }

    /** Where the anchor lies during the sweep, {x, z}. */
    private float[] swept(Cast cast, int since) {
        float a = cast.angle + cast.way * 0.95f * clamp((since - PAUSE) / (float) SWEEP, 0, 1);
        return new float[]{sin(a) * cast.reach, SHIP + cos(a) * cast.reach};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Cast cast : casts) {
            if (!cast.aimed) continue;
            int since = t - cast.lands;
            if (since >= 0 && since < 4) {
                float[] at = swept(cast, 0);
                hits.add(new Hit.Circle(at[0], at[1], HEAD * stage.size(), 0, 3));
            }
            if (since >= PAUSE && since < PAUSE + SWEEP) {
                float[] at = swept(cast, since);
                hits.add(new Hit.Lane(0, SHIP, at[0], at[1], 0.45f, 0, 0.55f));
                hits.add(new Hit.Circle(at[0], at[1], 1.3f * stage.size(), 0, 2.4f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Cast cast : casts) {
            if (t != cast.lock) continue;
            float dx = stage.target.pos.x, dz = stage.target.pos.z - SHIP;
            cast.angle = heading(dx, dz);
            cast.reach = Math.max(3, (float) Math.hypot(dx, dz));
            cast.aimed = true;
            replan();
            f.sound("item.trident.throw", 0, 4, SHIP, 4f, 0.5f);
        }
        float rise = smooth(t / 20f);
        f.bone(ship).at(0, -6 * (1 - rise) + 0.12f * sin(t * 0.07), SHIP + 0.6f).rotZ(0.03 * sin(t * 0.05));
        Cast now = null;
        for (Cast cast : casts) {
            if (cast.aimed && t >= cast.lock) now = cast;
        }
        float bowY = 5.6f, bowZ = SHIP - 2.2f;
        float x = 0, y = 3, z = bowZ, tilt = 0, face = PI;
        if (now != null) {
            int since = t - now.lands;
            float[] spot = swept(now, Math.max(0, Math.min(since, PAUSE + SWEEP)));
            face = now.angle;
            if (since < 0) {
                float k = clamp((t - now.lock) / (float) (now.lands - now.lock), 0, 1);
                x = lerp(0, spot[0], k);
                z = lerp(bowZ, spot[1], k);
                y = lerp(3, 0, k) + 7 * sin(k * PI);
                tilt = (1 - k) * TAU;
                if (t % 3 == 0) f.particle("FALLING_WATER", x, y + 2, z, 8, 0.6f);
            } else if (since < PAUSE + SWEEP) {
                x = spot[0];
                y = 0;
                z = spot[1];
                if (since >= PAUSE && t % 3 == 0) {
                    f.particle("SPLASH", x, 0.3f, z, 14, 0.7f);
                    f.particle("BUBBLE_POP", x * 0.5f, 0.2f, (z + SHIP) / 2, 8, 0.8f);
                    f.sound("block.chain.place", x, 0.5f, z, 3f, 0.5f);
                }
            } else {
                float k = smooth((since - PAUSE - SWEEP) / (float) REEL);
                x = lerp(spot[0], 0, k);
                y = lerp(0, 3, k);
                z = lerp(spot[1], bowZ, k);
            }
            if (since == 0) {
                burst(f, x, 0.5f, z, 4f);
                f.sound("block.anvil.land", x, 0.5f, z, 3f, 0.5f);
                f.particle("SPLASH", x, 0.5f, z, 60, 1.6f);
            }
            if (since == PAUSE - 8) f.sound("entity.iron_golem.attack", 0, 3, SHIP, 4f, 0.5f);
        }
        f.bone(anchor).at(x, y - 6 * (1 - rise), z).rotY(face).rotX(tilt);
        // The chain sags from the bowsprit and lies along the floor while it sweeps
        boolean dragging = now != null && t >= now.lands + PAUSE && t < now.lands + PAUSE + SWEEP;
        float[] last = {0, bowY * rise, bowZ};
        for (int i = 0; i < LINKS; i++) {
            float k = (i + 1) / (float) LINKS;
            float[] next;
            if (dragging) {
                // Down the prow, then flat along the floor on the line that hurts
                next = i == 0 ? new float[]{0, 0.3f, SHIP}
                        : new float[]{lerp(0, x, (i) / (float) (LINKS - 1)), 0.3f, lerp(SHIP, z, i / (float) (LINKS - 1))};
            } else {
                next = new float[]{lerp(0, x, k), lerp(bowY * rise, y + 3.2f, k) - 1.6f * sin(k * PI), lerp(bowZ, z, k)};
                next[1] = Math.max(0.2f, next[1]);
            }
            stretch(f.bone(links[i]), last[0], last[1], last[2], next[0], next[1], next[2]);
            last = next;
        }
        if (t == 2) f.sound("ambient.underwater.exit", 0, 3, SHIP, 4f, 0.7f);
    }

    @Override
    protected int warningColour() {
        return TIDE;
    }
}
