package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A warder on a gantry hurls manacles to clap on you. Punch each one back and it clamps onto him instead:
 * enough of them and he is the one hauled off. His whip cracks where you stood as each one goes home.
 */
public class ReturnToSender extends CellTask {
    private static final float RAIL = 8.2f, PLATFORM = 1.3f;

    private Bone tower, warder, shot;
    private Bone[] worn;
    private Tasks.Volley volley;
    private float warderX, walkTo, aimX, aimZ;
    private int irons, flight, clapped, clappedAt, nextThrow;
    private float[] shotAt = new float[3];

    @Override
    protected void make() {
        irons = Math.round(stage.option("irons"));
        flight = Math.max(28, pace(stage.option("flight-ticks")));
        warderX = stage.random.nextFloat() * 6 - 3;
        walkTo = warderX;
        nextThrow = stage.warn();

        tower = bone();
        for (int i = -2; i <= 2; i++) {
            Irons.box(tower, "spruce_planks", i * 2.4f, PLATFORM - 0.1f, RAIL + 0.4f, 2.4f, 0.2f, 1.6f);
            Irons.post(tower, i * 2.4f, RAIL + 1.0f, PLATFORM, 0.25f);
        }
        Irons.bars(tower, -6, RAIL + 1.2f, 6, RAIL + 1.2f, PLATFORM + 2.2f, 1.2f);
        warder = bone();
        Irons.warder(warder, 0.9f);
        worn = new Bone[4];
        for (int i = 0; i < worn.length; i++) {
            worn[i] = bone();
            Irons.ball(worn[i], 0.34f);
            Irons.chain(worn[i], 0, 0.4f, 0, 0, 1.1f, 0, 0.1f);
        }
        shot = bone();
        Irons.manacle(shot, "iron_block", 0.55f * size());
    }

    @Override
    protected int window() {
        return real(90 + irons * (flight * 1.5f + 64));
    }

    @Override
    protected String task() {
        return "Punch his manacles back at him!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley == null) {
            warderX += Math.max(-0.3f, Math.min(0.3f, walkTo - warderX));
            if (t < nextThrow) return;
            aimX = stage.target.pos.x;
            aimZ = stage.target.pos.z;
            float out = (float) Math.hypot(aimX, aimZ);
            if (out > 7.5f || aimZ > 5) {
                if (out > 7.5f) {
                    aimX *= 7.5f / out;
                    aimZ *= 7.5f / out;
                }
                aimZ = Math.min(aimZ, 5);
            }
            volley = new Tasks.Volley(warderX, PLATFORM + 2.1f, RAIL - 0.6f, aimX, aimZ, t, flight, 0);
            f.sound("entity.player.attack.sweep", warderX, 3, RAIL, 3f, 0.6f);
            f.sound("item.armor.equip_chain", warderX, 3, RAIL, 3f, 0.7f);
        }
        boolean landed = volley.update(f, t);
        shotAt = volley.at(t);
        if (volley.returned() > 0) {
            clapped++;
            clappedAt = t;
            volley = null;
            nextThrow = t + pace(16);
            walkTo = stage.random.nextFloat() * 8 - 4;
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.4f * size(), 0, 2.6f), t, lead(), 4);
            f.sound("block.iron_trapdoor.close", warderX, 2, RAIL, 3f, 0.5f);
            f.sound("entity.iron_golem.hurt", warderX, 2, RAIL, 3f, 1.2f);
            f.particle("CRIT", warderX, 2.6f, RAIL, 40, 0.6f);
        } else if (landed) {
            strike(new Hit.Circle(aimX, aimZ, 1.2f * size(), 0, 2.6f), t, 0, 3);
            volley = null;
            nextThrow = t + pace(16);
            walkTo = stage.random.nextFloat() * 8 - 4;
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (volley != null && id.equals(Tasks.Volley.ID)) volley.strike(now);
    }

    @Override
    protected boolean done() {
        return clapped >= irons;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -5 * (1 - rise);
        f.bone(tower).at(0, sink, 0);
        // Once enough irons are on him, he is dragged off over the back wall
        int gone = succeeded() ? t - succeededAt() : 0;
        float slumped = Math.min(clapped, irons) / (float) irons;
        f.bone(warder).at(warderX, PLATFORM + sink + gone * 0.16f, RAIL + 0.3f + gone * 0.3f)
                .rotY(Math.PI).rotX(gone * 0.14f + slumped * 0.18f * (clappedAt + 8 > t ? 2 : 1));
        for (int i = 0; i < worn.length; i++) {
            if (i >= clapped) {
                f.bone(worn[i]).hide();
                continue;
            }
            f.bone(worn[i]).at(warderX + (i - 1) * 0.55f, PLATFORM + 0.34f + sink + gone * 0.1f,
                    RAIL - 0.35f + gone * 0.3f);
        }
        if (volley != null) {
            f.bone(shot).at(shotAt[0], shotAt[1], shotAt[2]).rotY(t * 0.7).rotX(0.3);
            if (t % 2 == 0) f.particle(volley.returning() ? "ENCHANTED_HIT" : "CRIT", shotAt[0], shotAt[1], shotAt[2], 4, 0.2f);
            if (!volley.returning() && t % 4 == 0) f.dust(0xFF5030, aimX, 0.2f, aimZ, 10, 0.5f, 1.2f);
        } else {
            f.bone(shot).at(warderX + 0.6f, PLATFORM + 1.5f + sink, RAIL - 0.2f).rotY(t * 0.3);
            if (gone > 0) f.bone(shot).hide();
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (volley == null || volley.returning()) return Coach.NONE;
        return volley.coach(me, t, "Punch it back!");
    }
}
