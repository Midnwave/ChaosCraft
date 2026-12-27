package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The doomsmith's branding irons, straight out of the forge. Carry each to the quenching trough, but
 * it burns your hands: dip it in a pail on the way before your grip goes. The hammer follows you.
 */
class TooHotToHold extends DoomJob {
    private static final float[] FORGE = {0, 6.2f};
    private static final float[] TROUGH = {0, -6.2f};

    private final Brands.Debt debt = new Brands.Debt();
    private final List<float[]> slams = new ArrayList<>();
    private Bone forge, trough, iron, hammer;
    private Bone[] pails;
    private float[][] pail;
    private float ix, iz, safeX, safeZ;
    private UUID holder;
    private int heat, rest, quenched, irons, grip;
    private boolean dipped;

    @Override
    protected void make() {
        irons = Math.round(stage.option("irons"));
        grip = Math.round(stage.option("grip-ticks"));
        float side = stage.random.nextBoolean() ? 1 : -1;
        pail = new float[][]{{side * 5.2f, 2}, {side * 4.4f, -3.6f}};
        forge = bone();
        forge.add(block("blackstone", 0, 1.1f, 8.3f, 3.4f, 2.2f, 1.6f));
        forge.add(block("shroomlight", 0, 1.0f, 7.5f, 1.4f, 1.0f, 0.2f));
        forge.add(block("polished_blackstone", 0, 2.6f, 8.3f, 2.4f, 0.8f, 1.2f));
        forge.add(block("blackstone", 0, 4.0f, 8.6f, 1.0f, 2.2f, 0.8f));
        for (float x : new float[]{-1.3f, 1.3f}) forge.add(block("chiseled_polished_blackstone", x, 1.0f, 7.5f, 0.5f, 2, 0.3f));
        forge.add(block("anvil", FORGE[0], 0.45f, FORGE[1], 0.9f, 0.9f, 0.9f));
        trough = bone();
        for (float x : new float[]{-1.2f, 1.2f}) trough.add(block("polished_andesite", x, 0.45f, TROUGH[1], 0.3f, 0.9f, 1.8f));
        for (float z : new float[]{-0.75f, 0.75f}) trough.add(block("polished_andesite", 0, 0.45f, TROUGH[1] + z, 2.1f, 0.9f, 0.3f));
        trough.add(block("blue_stained_glass", 0, 0.55f, TROUGH[1], 2.1f, 0.5f, 1.2f));
        trough.add(block("sea_lantern", 0, 0.15f, TROUGH[1], 1.4f, 0.2f, 0.8f));
        pails = new Bone[2];
        for (int i = 0; i < 2; i++) {
            pails[i] = bone();
            band(pails[i], "iron_block", 0.6f, 10, 0.16f, 0.7f, 0.35f);
            add(pails[i], Shapes.disc("light_blue_stained_glass", 0.55f, 0.2f, 0.55f, 3));
            pails[i].add(block("iron_chain[axis=x]", 0, 0.95f, 0, 1.3f, 0.3f, 0.3f));
        }
        iron = bone();
        iron.add(block("polished_blackstone", 0, 0, -0.35f, 0.14f, 0.14f, 1.1f));
        iron.add(block("shroomlight", 0, 0, 0.35f, 0.55f, 0.55f, 0.18f).glow(0xFF6611));
        iron.add(block("orange_concrete", 0, 0, 0.3f, 0.7f, 0.16f, 0.12f));
        hammer = bone();
        hammer.add(block("iron_block", 0, 0.7f, 0, 2.2f, 1.4f, 1.4f));
        hammer.add(block("polished_blackstone", 0, 0.7f, 0, 2.4f, 0.4f, 1.6f));
        hammer.add(block("stripped_dark_oak_log", 0, 3.0f, 0, 0.4f, 3.4f, 0.4f));
        ix = safeX = FORGE[0];
        iz = safeZ = FORGE[1];
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return irons * (grip * 2 + 120) + 60;
    }

    @Override
    protected String task() {
        return "Iron to the trough! Dip it on the way";
    }

    private int every() {
        return Math.max(34, ticks(stage.option("hammer-every")));
    }

    private float crush() {
        return Brands.limit(1.6f * stage.size(), 1.2f, 2.2f);
    }

    private float ringAt(int t) {
        int since = t - stage.warn() - 40;
        if (since < 0) return -1;
        float radius = 1.5f + (since % 90) * 0.3f * Math.min(1.4f, stage.speed());
        return radius < 16 ? radius : -1;
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] slam : slams) {
            if (t >= slam[2] && t < slam[2] + 3) hits.add(new Hit.Circle(slam[0], slam[1], crush(), 0, 3));
        }
        float ring = ringAt(t);
        if (ring > 0) hits.add(new Hit.Ring(FORGE[0], FORGE[1], ring, 0.6f, 0, 0.7f));
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        Actor who = Brands.find(stage, holder);
        if (t >= stage.warn() && (t - stage.warn()) % every() == 0 && t < deadline() - 30) {
            Actor at = who != null ? who : stage.target;
            float[] spot = within(at.pos.x, at.pos.z, 0, 0, yardRadius());
            slams.add(new float[]{spot[0], spot[1], t + 28});
        }
        if (quenched >= irons) return;
        if (rest > 0) rest--;
        if (who == null) {
            holder = null;
            if (rest > 0) return;
            for (Actor actor : stage.actors) {
                if (Brands.on(actor, ix, iz, 1.3f)) {
                    holder = actor.id;
                    heat = 0;
                    f.sound("item.armor.equip_iron", ix, 1, iz, 2f, 0.8f);
                    break;
                }
            }
            return;
        }
        ix = who.pos.x;
        iz = who.pos.z;
        heat++;
        float[] wet = null;
        for (float[] p : pail) if (who.distanceXZ(p[0], p[1]) <= 1.6f) wet = p;
        if (wet != null) {
            if (!dipped) Brands.hiss(f, wet[0], 1, wet[1]);
            safeX = wet[0];
            safeZ = wet[1];
            heat = 0;
        }
        dipped = wet != null;
        if (who.distanceXZ(TROUGH[0], TROUGH[1]) <= 1.8f) {
            quenched++;
            stage.release(who);
            Brands.hiss(f, TROUGH[0], 1, TROUGH[1]);
            f.sound("block.anvil.use", TROUGH[0], 1, TROUGH[1], 2f, 1.3f);
            holder = null;
            ix = safeX = FORGE[0];
            iz = safeZ = FORGE[1];
            rest = 10;
        } else if (heat >= grip) {
            Brands.burn(f, who);
            debt.brand(f, who);
            f.sound("entity.player.hurt_on_fire", ix, 1, iz, 2f, 0.8f);
            holder = null;
            ix = safeX;
            iz = safeZ;
            rest = 24;
        }
    }

    @Override
    protected boolean done() {
        return quenched >= irons;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        boolean over = succeeded() || t >= deadline();
        f.bone(forge).at(0, -4.5f * (1 - rise), 0);
        f.bone(trough).at(0, -1.6f * (1 - rise), 0);
        for (int i = 0; i < 2; i++) f.bone(pails[i]).at(pail[i][0], -1.4f * (1 - rise), pail[i][1]);

        float y = holder != null ? 2.3f : 1.15f + sin(t * 0.15) * 0.1f;
        Frame.State bar = f.bone(iron).at(ix, y - 2 * (1 - rise), iz).rotY(t * 0.08);
        if (over) bar.hide();
        else {
            if (t % 3 == 0) f.particle("SMALL_FLAME", ix, y, iz, 2, 0.2f);
            if (holder != null && t % 3 == 0) {
                // The grip meter: sparks filling round the carrier
                float full = heat / (float) grip;
                Actor who = Brands.find(stage, holder);
                int dots = Math.round(16 * full);
                for (int i = 0; i < dots && who != null; i++) {
                    double a = TAU * i / 16;
                    f.dust(full > 0.7f ? 0xFF2200 : 0xFFCC33, ix + sin(a) * 0.9f, who.air + 0.2f,
                            iz + cos(a) * 0.9f, 1, 0, 1.3f);
                }
                if (full > 0.7f && t % 6 == 0) f.sound("block.lava.pop", ix, 2, iz, 2f, 1.6f);
            }
        }

        float[] next = null;
        for (float[] slam : slams) if (t <= slam[2] + 8) {
            next = slam;
            break;
        }
        Frame.State head = f.bone(hammer);
        if (next == null || over) head.hide();
        else {
            int left = (int) next[2] - t;
            float drop = left > 12 ? 6 : Math.max(0, left / 12f) * 6;
            head.at(next[0], drop, next[1]).scale(stage.size() > 1.2f ? 1.2f : 1, 1, 1);
            if (left == 0) {
                f.sound("block.anvil.land", next[0], 1, next[1], 3f, 0.5f);
                f.particle("EXPLOSION", next[0], 0.4f, next[1], 3, 0.8f);
                f.particle("LAVA", next[0], 0.4f, next[1], 14, 1f);
            }
        }
        float ring = ringAt(t);
        if (ring > 0 && !over && t % 2 == 0) {
            halo(f, 0xFF8822, FORGE[0], FORGE[1], ring, 0.3f, Math.min(70, Math.round(ring * 5)));
            if (ring < 2) f.sound("block.anvil.place", FORGE[0], 1, FORGE[1], 3f, 0.7f);
        }
        if (t % 4 == 0 && !succeeded()) f.particle("CAMPFIRE_COSY_SMOKE", 0, 5.2f, 8.6f, 2, 0.2f);
        if (t % 6 == 0) {
            for (float[] p : pail) f.particle("SPLASH", p[0], 0.8f, p[1], 3, 0.3f);
            halo(f, Brands.COOL, TROUGH[0], TROUGH[1], 1.8f, 0.15f, 14);
        }
        if (t == 2) f.sound("block.blastfurnace.fire_crackle", 0, 2, 8, 4f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (holder == null) return Coach.run(ix, iz, "Take the iron");
        if (!holder.equals(me.id)) return Coach.NONE;
        float far = me.distanceXZ(TROUGH[0], TROUGH[1]);
        int left = grip - heat;
        if (far / 0.24f < left - 6) return Coach.run(TROUGH[0], TROUGH[1], "Into the trough!");
        float[] best = null;
        float ahead = far - 1;
        for (float[] p : pail) {
            float from = (float) Math.hypot(p[0] - TROUGH[0], p[1] - TROUGH[1]);
            if (from < ahead && me.distanceXZ(p[0], p[1]) / 0.24f < left - 4) {
                best = p;
                ahead = from;
            }
        }
        if (best == null) {
            for (float[] p : pail) {
                if (best == null || me.distanceXZ(p[0], p[1]) < me.distanceXZ(best[0], best[1])) best = p;
            }
        }
        return Coach.run(best[0], best[1], "Dip it in the pail");
    }
}
