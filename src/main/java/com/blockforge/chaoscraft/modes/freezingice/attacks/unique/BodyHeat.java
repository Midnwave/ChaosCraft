package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.Route;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The air itself will kill you. Away from a fire you live on your own body heat, shown as a ring that
 * shrinks round you, and the frostbitten have less of it. Each time a fire starts to die two more are
 * lit: one of dry wood, and one of green that smokes and gives out almost at once.
 */
public class BodyHeat extends DodgeScript {
    private static final float WARM = 2.6f, YARD = 12;
    private static final int LAST = 40, DAMP = 36;

    private int hops, hop;
    /** For each hop: the good fire x, z and the green one x, z. */
    private float[][] spots;
    private final Map<UUID, Integer> exposed = new HashMap<>();
    private final Map<UUID, Integer> grace = new HashMap<>();
    private final Bone[] logs = new Bone[4], fires = new Bone[4], halos = new Bone[4];
    private final List<float[]> drops = new ArrayList<>();
    private Bone shard;
    private Route route;

    @Override
    protected void build() {
        hops = Math.round(stage.option("hops"));
        hop = Math.max(60, Math.round(stage.option("hop-ticks") / stage.speed()));
        spots = new float[hops][];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < hops; i++) {
            float spread = 0.75f + stage.random.nextFloat() * 0.3f;
            float x = sin(a) * 6.5f, z = cos(a) * 6.5f;
            float other = a + (stage.random.nextBoolean() ? spread : -spread);
            // The green one stands just as temptingly on the other side
            spots[i] = new float[]{x, z, sin(other + 0.9f) * 6.5f, cos(other + 0.9f) * 6.5f};
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.1f + stage.random.nextFloat() * 0.5f);
        }
        rail(Fence.circle(0, 0, YARD));
        for (int i = 0; i < 4; i++) {
            ColdKit.firewood(logs[i] = bone(), 1.0f);
            ColdKit.flames(fires[i] = bone(), 1.2f);
            halos[i] = bone();
            ring(halos[i], "orange_stained_glass", WARM, 26, 0.22f, 0.08f, 0.06f);
        }
        shard = bone();
        icicle(shard, 0, 2.6f, 0, 2.6f, 0.8f);
    }

    private int lightAt(int i) {
        return stage.warn() + i * hop;
    }

    /** Each good fire outlives the lighting of the next by a little. */
    private int diesAt(int i) {
        return lightAt(i) + hop + LAST;
    }

    @Override
    public int duration() {
        return lightAt(hops) + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private boolean warm(int t, float x, float z) {
        for (int i = 0; i < hops; i++) {
            if (t >= lightAt(i) && t < diesAt(i) && length(x - spots[i][0], z - spots[i][1]) <= WARM) return true;
            if (t >= lightAt(i) && t < lightAt(i) + DAMP && length(x - spots[i][2], z - spots[i][3]) <= WARM) return true;
        }
        return false;
    }

    private int grace(Actor actor) {
        return grace.computeIfAbsent(actor.id, id -> 56 - ColdKit.cold(stage, actor) / 8);
    }

    private List<Hit> falling(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : drops) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 0.9f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void frame(int t, Frame f) {
        boolean running = t >= stage.warn() && t < lightAt(hops);
        for (Actor actor : stage.actors) {
            if (!running) break;
            if (warm(t, actor.pos.x, actor.pos.z)) {
                exposed.put(actor.id, 0);
                if (t % 14 == 0) ColdKit.warm(f, actor, 2);
                continue;
            }
            int out = exposed.merge(actor.id, 1, Integer::sum);
            int has = grace(actor);
            if (out > has && (out - has - 1) % 24 == 0) {
                // The bite itself chills: nothing on top, or a long night out would be the end
                ColdKit.bite(f, actor);
                shatter(f, actor.pos.x, 1.2f, actor.pos.z);
            }
            if (t % 3 == 0) {
                float left = clamp01(1 - out / (float) has);
                dustRing(f, actor.pos.x, actor.pos.z, 0.5f + 1.3f * left, left > 0.5f ? 0xFFAA33 : 0x66CCFF, 14);
            }
        }
        float rise = smooth(t / 16f);
        for (int k = 0; k < 4; k++) {
            f.bone(logs[k]).hide();
            f.bone(fires[k]).hide();
            f.bone(halos[k]).hide();
        }
        for (int i = 0; i < hops; i++) {
            int age = t - lightAt(i);
            // Cold logs show a moment before they catch
            if (age < -16 || t >= diesAt(i) + 8) continue;
            for (int g = 0; g < 2; g++) {
                if (g == 1 && age >= DAMP + 8) continue;
                int slot = (i % 2) * 2 + g;
                float x = spots[i][g * 2], z = spots[i][g * 2 + 1];
                int left = (g == 0 ? diesAt(i) : lightAt(i) + DAMP) - t;
                Frame.State wood = f.bone(logs[slot]);
                wood.visible = true;
                wood.at(x, -1.2f * (1 - smooth((age + 16) / 10f)), z);
                if (age < 0 || left <= 0) continue;
                float size = g == 0 ? (left < LAST ? 0.4f + 0.6f * left / LAST : 1) : 0.65f;
                ColdKit.burn(f, t, fires[slot], x, 0, z, size * rise);
                f.bone(fires[slot]).visible = true;
                Frame.State halo = f.bone(halos[slot]);
                halo.visible = true;
                halo.at(x, 0, z).scale(1 + 0.03f * sin(t * 0.4), 1, 1 + 0.03f * sin(t * 0.4));
                if (g == 1 && t % 2 == 0) {
                    f.particle("LARGE_SMOKE", x, 1.6f, z, 4, 0.3f);
                    f.particle("SMOKE", x, 0.8f, z, 6, 0.5f);
                }
                if (g == 0 && left < LAST && t % 4 == 0) {
                    f.particle("SMOKE", x, 1.8f, z, 3, 0.2f);
                    if (t % 8 == 0) f.sound("block.campfire.crackle", x, 1, z, 3f, 0.6f);
                }
                if (age == 0) f.sound("item.firecharge.use", x, 1, z, 4f, g == 0 ? 0.8f : 1.5f);
                if (left == 1) f.sound("block.fire.extinguish", x, 1, z, 3f, 0.8f);
            }
        }
        if (running && (t - stage.warn()) % 38 == 30) {
            Actor prey = ColdKit.coldest(stage);
            drops.add(new float[]{prey.pos.x, prey.pos.z, t + 30});
        }
        for (Hit hit : falling(t)) f.hit(hit);
        float[] drop = drops.isEmpty() ? null : drops.getLast();
        int due = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || due < -5) f.bone(shard).hide();
        else {
            float u = clamp01(due / 30f);
            f.bone(shard).at(drop[0], 9 * u * u, drop[1]);
            if (due > 0 && t % 5 == 0) dustRing(f, drop[0], drop[1], 0.9f, 0xFF4030, 10);
            if (due == 0) shatter(f, drop[0], 0.4f, drop[1]);
        }
        if (t == 2) f.notice("Stay in the firelight. Green wood smokes and dies", 0xFFD84A);
        if (t % 4 == 0) frost(f, sin(t * 0.09) * 8, 3, cos(t * 0.09) * 8, 14, 3);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (route == null) route = new Route(this::falling);
        int i = Math.min(hops - 1, Math.max(0, (t - stage.warn()) / hop));
        // A moment to see which of the two smokes
        if (i > 0 && t < lightAt(i) + 6) i--;
        int k = ColdKit.index(stage, me);
        float a = k * 2.2f;
        float r = Math.min(1, k) * 1.1f;
        Coach wish = t < stage.warn() - 16 ? Coach.NONE
                : Coach.run(spots[i][0] + sin(a) * r, spots[i][1] + cos(a) * r, "To the dry fire");
        return route.steer(t, me, fence(t), wish);
    }
}
