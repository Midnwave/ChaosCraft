package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The dam holding back the flood has a hole in it. Drag each obsidian keystone into the breach while
 * surges of heat pour through. The stone is heavy: jump a surge and you drop it where you are.
 */
class TheKeystone extends DoomJob {
    private static final float WALL = 11.2f;
    private static final float[] BREACH = {0, 9.2f};

    private Bone dam, gate, stone;
    private Bone[] plugs, surges;
    private float[][] from;
    private float ix, iz;
    private UUID holder;
    private int rest, set, stones;

    @Override
    protected void make() {
        stones = Math.round(stage.option("keystones"));
        float side = stage.random.nextBoolean() ? 1 : -1;
        from = new float[stones][];
        for (int i = 0; i < stones; i++) from[i] = new float[]{side * (i % 2 == 0 ? 6 : -6), -5.5f};
        dam = bone();
        for (float s : new float[]{-1, 1}) {
            for (int i = 0; i < 4; i++) {
                float x = s * (2.6f + i * 2.2f);
                dam.add(block("blackstone", x, 1.6f, WALL + 0.4f, 2.2f, 3.2f, 1.4f));
                dam.add(block("polished_blackstone_bricks", x, 3.4f, WALL + 0.4f, 2.3f, 0.5f, 1.6f));
            }
            dam.add(block("deepslate_tiles", s * 1.9f, 2.4f, WALL + 0.2f, 0.9f, 4.8f, 1.9f));
            dam.add(block("sea_lantern", s * 1.9f, 5.0f, WALL + 0.2f, 0.6f, 0.4f, 0.6f));
            for (int i = 0; i < 3; i++) {
                dam.add(block("deepslate_bricks", s * (3.4f + i * 2.6f), 0.8f, WALL - 0.5f, 0.6f, 2.0f, 1.0f).rotX(0.3));
            }
        }
        gate = bone();
        // The scalding ash slurry it holds back
        gate.add(block("gray_stained_glass", 0, 1.6f, WALL + 1.0f, 3.0f, 3.2f, 0.3f));
        gate.add(block("tuff", 0, 0.4f, WALL + 1.2f, 2.4f, 0.8f, 0.3f));
        plugs = new Bone[stones];
        for (int i = 0; i < stones; i++) {
            plugs[i] = bone();
            float tall = 3.2f / stones;
            plugs[i].add(block("obsidian", 0, tall * i + tall / 2, WALL + 0.5f, 2.9f, tall * 0.98f, 1.2f));
            plugs[i].add(block("crying_obsidian", 0.5f, tall * i + tall / 2, WALL - 0.12f, 0.6f, tall * 0.5f, 0.1f));
        }
        stone = bone();
        stone.add(block("obsidian", 0, 0, 0, 0.95f, 0.8f, 0.95f));
        stone.add(block("crying_obsidian", 0, 0, 0, 1.0f, 0.3f, 0.5f));
        stone.add(block("gilded_blackstone", 0, 0.45f, 0, 0.6f, 0.2f, 0.6f));
        surges = new Bone[3];
        for (int k = 0; k < surges.length; k++) {
            surges[k] = bone();
            for (int i = 0; i < 14; i++) {
                float x = -9.75f + i * 1.5f;
                surges[k].add(block("gray_stained_glass", x, 0.25f, 0, 1.5f, 0.45f, 0.5f));
                surges[k].add(block("light_gray_stained_glass", x + 0.3f, 0.55f, 0, 0.6f, 0.2f + (i % 3) * 0.07f, 0.35f));
            }
        }
        ix = from[0][0];
        iz = from[0][1];
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return stones * 250 + 60;
    }

    @Override
    protected String task() {
        return "Plug the breach - jumping drops the stone!";
    }

    private int every() {
        return Math.max(45, ticks(stage.option("surge-every")));
    }

    private float pace() {
        return Math.min(0.45f, 0.26f * stage.speed());
    }

    /** Where surge w is on tick t, or NaN when it is not on the floor. */
    private float at(int w, int t) {
        int since = t - stage.warn() - 20 - w * every();
        if (since < 0) return Float.NaN;
        float z = 10.5f - since * pace();
        return z < -13 ? Float.NaN : z;
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int last = (t - stage.warn() - 20) / every();
        for (int w = Math.max(0, last - 3); w <= last; w++) {
            float z = at(w, t);
            if (!Float.isNaN(z)) hits.add(new Hit.Rect(0, z, 13, 0.3f, 0, 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (set >= stones) return;
        if (rest > 0) rest--;
        Actor who = Brands.find(stage, holder);
        if (who == null) {
            holder = null;
            if (rest > 0) return;
            for (Actor actor : stage.actors) {
                if (Brands.on(actor, ix, iz, 1.3f) && actor.air < 0.3f) {
                    holder = actor.id;
                    f.sound("block.deepslate.place", ix, 1, iz, 2f, 0.6f);
                    break;
                }
            }
            return;
        }
        ix = who.pos.x;
        iz = who.pos.z;
        if (who.air > 0.45f) {
            holder = null;
            rest = 14;
            f.sound("block.stone.hit", ix, 0.5f, iz, 3f, 0.5f);
            f.particle("LARGE_SMOKE", ix, 0.4f, iz, 8, 0.4f);
        } else if (who.distanceXZ(BREACH[0], BREACH[1]) <= 1.8f) {
            set++;
            holder = null;
            rest = 10;
            f.affect("scorch", -1, 0, 0, 20);
            Brands.hiss(f, 0, 1.6f, WALL - 0.6f);
            f.sound("block.anvil.land", 0, 1, WALL, 3f, 0.5f);
            if (set < stones) {
                ix = from[set][0];
                iz = from[set][1];
            }
        }
    }

    @Override
    protected boolean done() {
        return set >= stones;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(dam).at(0, -5.5f * (1 - rise), 0);
        Frame.State hole = f.bone(gate).at(0, -4 * (1 - rise), 0);
        if (set >= stones) hole.hide();
        for (int i = 0; i < stones; i++) {
            Frame.State plug = f.bone(plugs[i]).at(0, 0, 0);
            if (i >= set) plug.hide();
        }
        boolean over = succeeded() || t >= deadline();
        Frame.State block = f.bone(stone);
        if (over || set >= stones) block.hide();
        else {
            block.at(ix, holder != null ? 2.4f : 0.45f, iz).rotY(holder != null ? t * 0.04 : 0);
            if (holder == null && t % 4 == 0) f.particle("REVERSE_PORTAL", ix, 1.1f, iz, 4, 0.3f);
            if (t % 5 == 0) halo(f, Brands.COOL, BREACH[0], BREACH[1], 1.8f, 0.15f, 14);
        }
        int shown = 0;
        int last = Math.max(-1, (t - stage.warn() - 20) / every());
        for (int w = last; w >= 0 && shown < surges.length && !over; w--) {
            float z = at(w, t);
            if (Float.isNaN(z)) continue;
            f.bone(surges[shown]).at(0, 0, z).scale(1, smooth((10.5f - z) / 2), 1);
            if (t % 3 == 0) {
                for (int i = -2; i <= 2; i++) f.particle("SMALL_FLAME", i * 4, 0.7f, z, 2, 1.2f);
            }
            if (z > 10.5f - pace()) f.sound("block.lava.extinguish", 0, 1, 9, 3f, 0.5f);
            shown++;
        }
        while (shown < surges.length) f.bone(surges[shown++]).hide();
        if (set < stones && t % 5 == 0) f.particle("LAVA", 0, 1.4f, WALL + 0.6f, 4, 0.9f);
        if (t % 40 == 0 && !succeeded()) f.sound("block.lava.ambient", 0, 2, WALL, 4f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (holder == null) return Coach.run(ix, iz, "Take the keystone");
        return holder.equals(me.id) ? Coach.run(BREACH[0], BREACH[1], "Into the breach!") : Coach.NONE;
    }
}
