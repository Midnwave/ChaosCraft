package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Buy your way past the turnkey. Silver marks lie at the far edges of the yard. Two gold bars sit close
 * in, worth three apiece, but each snaps a shackle on whoever takes it. Pay up without touching the gold
 * and he strikes one off instead.
 */
public class BloodMoney extends CellTask {
    private final Tasks.Pickups silver = new Tasks.Pickups(), gold = new Tasks.Pickups();
    private Bone[] coin, bar, jaws;
    private Bone turnkey, chest, lid;
    private int price, paid, greed, nextCage, takenBar = -1, tookAt = -100;
    private float[] takenAt;

    @Override
    protected void make() {
        price = Math.round(stage.option("price"));
        int coins = price + 1;
        double turned = stage.random.nextDouble() * Math.PI * 2;
        coin = new Bone[coins];
        takenAt = new float[coins];
        for (int i = 0; i < coins; i++) {
            float[] p = around(i, coins, 7.4f + stage.random.nextFloat(), (float) turned);
            silver.add(p[0], p[1]);
            coin[i] = bone();
            Irons.disc(coin[i], "iron_block", 0.45f, 0.14f, 0);
            Irons.box(coin[i], "smooth_stone", 0, 0.09f, 0, 0.28f, 0.06f, 0.28f).glow(0xD8E8FF);
        }
        bar = new Bone[2];
        jaws = new Bone[2];
        for (int i = 0; i < 2; i++) {
            float[] p = around(i, 2, 4.8f, (float) (turned + Math.PI / coins));
            gold.add(p[0], p[1]);
            bar[i] = bone();
            Irons.box(bar[i], "gold_block", 0, 0.2f, 0, 1.0f, 0.36f, 0.56f).glow(0xFFD24A);
            Irons.box(bar[i], "gold_block", 0, 0.5f, 0, 0.7f, 0.26f, 0.42f);
            jaws[i] = bone();
            Irons.ring(jaws[i], "netherite_block", 1.05f, 16, 0.16f, 0.14f, 0.07f);
            for (int k = 0; k < 10; k++) {
                double a = Math.PI * 2 * k / 10;
                Irons.box(jaws[i], "iron_block", sin(a) * 1.05f, 0.32f, cos(a) * 1.05f, 0.12f, 0.42f, 0.12f).rotY(a);
            }
        }
        turnkey = bone();
        Irons.warder(turnkey, 1.1f);
        chest = bone();
        Irons.box(chest, "dark_oak_planks", 0, 0.4f, 0, 1.4f, 0.8f, 0.9f);
        Irons.box(chest, "iron_block", 0, 0.4f, 0, 0.16f, 0.86f, 0.96f);
        lid = bone();
        Irons.box(lid, "dark_oak_planks", 0, 0.15f, 0.45f, 1.45f, 0.3f, 0.95f);
        nextCage = stage.warn() + pace(60);
    }

    @Override
    protected int window() {
        return real(150 + price * 55);
    }

    @Override
    protected String task() {
        return "Pay the turnkey. Silver is safe, gold bites.";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int i = silver.take(stage.actors);
        if (i >= 0) {
            paid++;
            takenAt[i] = t;
            f.sound("entity.experience_orb.pickup", silver.x(i), 1, silver.z(i), 2f, 1.4f);
            f.particle("END_ROD", silver.x(i), 0.8f, silver.z(i), 10, 0.3f);
        }
        int g = gold.take(stage.actors);
        if (g >= 0) {
            paid += 3;
            greed++;
            takenBar = g;
            tookAt = t;
            f.affect("shackles", 1, gold.x(g), gold.z(g), 1.6f);
            alreadyLoaded();
            f.sound("block.iron_trapdoor.close", gold.x(g), 1, gold.z(g), 3f, 0.5f);
            f.particle("ANGRY_VILLAGER", gold.x(g), 1.5f, gold.z(g), 6, 0.5f);
        }
        if (t >= nextCage) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.5f * size(), 0, 2.4f), t, lead(), 5);
            nextCage = t + pace(stage.option("cage-ticks"));
        }
    }

    @Override
    protected boolean done() {
        return paid >= price;
    }

    @Override
    protected void succeed(Frame f) {
        // Paying up takes a shackle off, but only for hands that never touched the gold
        if (greed == 0) super.succeed(f);
        f.sound("entity.villager.yes", 0, 2, 0, 3f, greed == 0 ? 1f : 0.7f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        for (int i = 0; i < coin.length; i++) {
            if (!silver.taken(i)) {
                f.bone(coin[i]).at(silver.x(i), 0.6f + 0.15f * sin(t * 0.15 + i) + sink * 0.5f, silver.z(i))
                        .rotY(t * 0.08).rotX(1.2);
            } else if (t - takenAt[i] < 10) {
                f.bone(coin[i]).at(silver.x(i), 0.6f + (t - takenAt[i]) * 0.3f, silver.z(i)).rotY(t * 0.5);
            } else {
                f.bone(coin[i]).hide();
            }
        }
        for (int i = 0; i < 2; i++) {
            boolean taken = gold.taken(i);
            if (taken) f.bone(bar[i]).hide();
            else f.bone(bar[i]).at(gold.x(i), sink * 0.3f, gold.z(i)).rotY(i + 0.4);
            float shut = taken ? 0.35f : 1;
            f.bone(jaws[i]).at(gold.x(i), sink * 0.2f + (taken ? 0.5f : 0), gold.z(i)).scale(shut, taken ? 1.8f : 1, shut);
            if (!taken && t % 6 == 0 && t >= stage.warn()) f.dust(0xFFD24A, gold.x(i), 1.0f, gold.z(i), 4, 0.3f, 1.2f);
        }
        f.bone(turnkey).at(0, sink, 9.3f).rotY(Math.PI);
        f.bone(chest).at(0, sink, 8.0f);
        double open = succeeded() ? -0.1 : -0.9 - 0.15 * sin(t * 0.1);
        f.bone(lid).at(0, 0.8f + sink, 7.55f).rotX(open);
        if (t % 8 == 0 && !succeeded() && t >= stage.warn()) {
            int lit = Math.min(price, paid);
            for (int i = 0; i < price; i++) {
                f.dust(i < lit ? 0x60FF60 : 0x606060, (i - (price - 1) / 2f) * 0.45f, 2.0f, 8.0f, 2, 0.02f, 1.4f);
            }
        }
        for (Strike strike : strikes) {
            if (strike.zone instanceof Hit.Circle c && t < strike.from && strike.from - t <= 14) {
                f.prop("cage" + strike.from, "item:iron_bars", c.x(), 0.8f + (strike.from - t) * 0.55f, c.z(), 0, 3f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return silver.coach(me, "Take the silver");
    }
}
