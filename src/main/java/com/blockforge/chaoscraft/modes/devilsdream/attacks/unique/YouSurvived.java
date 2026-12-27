package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * It throws everything at you, then tells you that you have won. There are lights, a cheer and a
 * present. None of it is true: the present bites, and the floor opens under whoever stands to enjoy it.
 */
final class YouSurvived extends Omen {
    private static final float YARD = 10;
    private static final float BITE = 2.6f;
    private static final int BEAT = 24;

    private Bone base, lid, banner;
    private Bone[] teeth, confetti;
    private int endings, flurry, calm, first, round;
    private float chestX, chestZ = 4;
    private int greedy, took = -1;

    @Override
    protected void build() {
        endings = count("endings");
        flurry = count("flurry");
        calm = timed(stage.option("calm-ticks"), 36);
        round = flurry * timed(BEAT, 20) + calm + 30;
        first = Math.max(stage.warn(), lead());
        hold(Fence.circle(0, 0, YARD));

        base = bone();
        box(base, "barrel", 0, 0.5f, 0, 1.6f, 1.0f, 1.1f);
        box(base, "gold_block", 0, 0.5f, -0.58f, 0.3f, 1.02f, 0.08f);
        lid = bone();
        box(lid, "stripped_dark_oak_log", 0, 0.2f, -0.55f, 1.65f, 0.4f, 1.15f);
        box(lid, "gold_block", 0, 0.2f, -0.55f, 0.32f, 0.44f, 1.18f);
        teeth = bones(2);
        for (int row = 0; row < 2; row++) {
            for (int i = -3; i <= 3; i++) {
                box(teeth[row], "bone_block", i * 0.23f, 0, -0.1f, 0.14f, 0.45f, 0.14f);
            }
        }
        banner = bone();
        box(banner, "gold_block", 0, 0, 0, 5.4f, 1.2f, 0.2f);
        box(banner, "lime_concrete", 0, 0, -0.12f, 5.0f, 0.85f, 0.06f);
        confetti = bones(18);
        String[] colours = {"red_concrete", "yellow_concrete", "lime_concrete", "light_blue_concrete", "pink_concrete"};
        for (int i = 0; i < confetti.length; i++) box(confetti[i], colours[i % colours.length], 0, 0, 0, 0.2f, 0.06f, 0.2f);
    }

    @Override
    public int duration() {
        return first + endings * round + 20;
    }

    @Override
    protected void step(int t, Frame f) {
        int beat = timed(BEAT, 20);
        int index = t < first - lead() ? -1 : (t - (first - lead())) / round;
        int in = t - (first - lead()) - index * round;
        if (index >= 0 && index < endings) {
            int won = flurry * beat;
            // The flurry: each blow booked a lead ahead, where everyone is now
            if (in < won && in % beat == 0) {
                if (in / beat % 2 == 0) {
                    for (Actor actor : stage.actors) {
                        threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.7f * big(), 0, 2.6f), t + lead(), 5);
                    }
                } else {
                    Waves.send(threats, 0, 0, t + lead(), YARD + 0.5f);
                }
            }
            int cheer = won + lead() + 6;
            if (in == cheer) {
                // The present lands a short run away, never under anyone
                Actor mark = stage.target;
                float best = -1e9f;
                for (int i = 0; i < 8; i++) {
                    float a = roll(0, TAU);
                    float[] at = within(mark.pos.x + sin(a) * 5.5f, mark.pos.z + cos(a) * 5.5f, YARD - 2.6f);
                    float score = -Math.abs(mark.distanceXZ(at[0], at[1]) - 5.5f);
                    if (score > best) {
                        best = score;
                        chestX = at[0];
                        chestZ = at[1];
                    }
                }
                greedy = 0;
                took = -1;
                f.notice("NIGHTMARE SURVIVED!", 0x55FF55);
                f.sound("ui.toast.challenge_complete", 0, 2, 0, 3f, 1f);
                threats.add(new Hit.Circle(chestX, chestZ, BITE, 0, 3), t + calm, 6);
                threats.add(new Hit.Circle(mark.pos.x, mark.pos.z, 2.4f * big(), 0, 3), t + calm, 6);
            }
            // Whoever stops to enjoy it is standing on the next one
            if (in == cheer + calm - lead()) {
                for (Actor actor : stage.actors) {
                    threats.add(new Hit.Circle(actor.pos.x, actor.pos.z, 1.8f * big(), 0, 3), t + lead(), 6);
                }
                if (fear().worst() >= 3) Waves.send(threats, 0, 0, t + lead() + 8, YARD + 0.5f);
            }
            if (in > cheer && in < cheer + calm && took < 0) {
                Actor mark = stage.target;
                if (mark.distanceXZ(chestX, chestZ) <= 2 && ++greedy >= 6) {
                    took = t;
                    fear().soothe(mark);
                    f.sound("block.amethyst_block.chime", chestX, 1, chestZ, 3f, 1.4f);
                    f.particle("HEART", chestX, 1.8f, chestZ, 8, 0.6f);
                }
            }
            scene(t, f, in - cheer);
        } else {
            scene(t, f, -1000);
        }
        Waves.draw(f, threats.at(t), 0xFF6060);
    }

    /** @param since ticks since the cheer, negative before it */
    private void scene(int t, Frame f, int since) {
        boolean shown = since >= 0 && since < calm + 14;
        if (!shown) {
            hide(f, base, lid, banner, teeth[0], teeth[1]);
            for (Bone bit : confetti) hide(f, bit);
            return;
        }
        float in = smooth(since / 8f);
        boolean bites = since >= calm - 4;
        float open = bites ? Math.max(0, 1 - (since - calm + 4) / 4f) : in;
        float grow = since >= calm ? 2 : 1;
        put(f, base, chestX, -1.2f * (1 - in), chestZ).scale(grow);
        put(f, lid, chestX, -1.2f * (1 - in) + grow, chestZ + 0.55f * grow).rotX(open * 1.3f).scale(grow);
        boolean showing = since >= calm - 14;
        Frame.State low = put(f, teeth[0], chestX, grow * 1.1f, chestZ - 0.45f * grow).scale(grow);
        Frame.State high = put(f, teeth[1], chestX, grow * (1.1f + open * 0.8f), chestZ - 0.45f * grow).scale(grow);
        if (!showing) {
            low.hide();
            high.hide();
        }
        Frame.State flag = put(f, banner, 0, 5.5f, 7);
        if (since >= calm) flag.hide();
        for (int i = 0; i < confetti.length; i++) {
            float fall = (since * 0.07f + i * 0.37f) % 4;
            Frame.State bit = put(f, confetti[i], sin(i * 2.4f) * (2 + i % 5), 4.2f - fall, cos(i * 2.4f) * (2 + i % 4))
                    .rotY(since * 0.2f + i);
            if (since >= calm) bit.hide();
        }
        if (since % 14 == 0 && since < calm - 10) f.particle("FIREWORK", 0, 4, 0, 40, 4);
        if (since == calm) {
            f.sound("entity.evoker_fangs.attack", chestX, 1, chestZ, 4f, 0.6f);
            f.sound("entity.witch.celebrate", chestX, 2, chestZ, 4f, 0.5f);
            f.notice("No you didn't", 0xFF3030);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return me.distanceXZ(0, 0) > 6 ? Coach.go(0, 0, "Don't trust it") : Coach.NONE;
    }
}
