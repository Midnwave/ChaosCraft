package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil deals you in. A fan of cards flies from a red hand: slip between two of them, then sneak
 * under the ace that comes skimming after.
 */
final class CardFan extends ReflexHunt {
    private static final float AWAY = 9, FAR = 18, APART = 2.2f / AWAY;

    private Bone hand, ace;
    private Bone[] cards;
    private int volleys, dealt, tell, period, first, flight, aceFlight;
    private float speed, aceSpeed, width, handX, handZ, aim;
    private float[] rays;

    @Override
    protected void build() {
        volleys = count("volleys");
        dealt = count("cards");
        tell = span(stage.option("tell-ticks"), 14);
        speed = 0.8f * pace();
        aceSpeed = 0.62f * pace();
        width = 0.9f * Math.min(1.1f, big());
        flight = (int) Math.ceil(FAR / speed);
        aceFlight = (int) Math.ceil(FAR / aceSpeed);
        period = tell + 10 + aceFlight + 8;
        first = Math.max(2, stage.warn() - tell);
        rays = new float[dealt];

        hand = bone();
        Sculpt.palm(hand, "red_concrete", "black_concrete", 1.5f);
        for (int i = -2; i <= 2; i++) {
            float lean = i * 0.3f;
            hand.add(part("smooth_quartz", sin(lean) * 1.6f, 0.4f + cos(lean) * 1.6f, -0.45f - 0.03f * i, 0.8f, 1.3f,
                    0.06f).rotZ(-lean));
        }
        cards = bones(dealt);
        for (int i = 0; i < dealt; i++) {
            box(cards[i], "smooth_quartz", 0, 1.2f, 0, 0.12f, 1.9f, 1.2f);
            for (int side = -1; side <= 1; side += 2) {
                String ink = i % 2 == 0 ? "red_concrete" : "black_concrete";
                cards[i].add(part(ink, side * 0.08f, 1.2f, 0, 0.04f, 0.45f, 0.45f).rotX(PI / 4));
            }
        }
        ace = bone();
        box(ace, "smooth_quartz", 0, 0, 0, 11, 0.14f, 1.4f);
        ace.add(part("red_concrete", 0, 0.09f, 0, 0.8f, 0.04f, 0.8f).rotY(PI / 4));
        for (int side = -1; side <= 1; side += 2) box(ace, "gold_block", side * 5.2f, 0, 0, 0.3f, 0.18f, 1.45f);
        hold(Fence.circle(0, 0, AWAY));
    }

    @Override
    public int duration() {
        return first + volleys * period + 12;
    }

    private void deal(int t, int n) {
        Actor prey = victim(n);
        float a = roll(0, TAU);
        handX = prey.pos.x + sin(a) * AWAY;
        handZ = prey.pos.z + cos(a) * AWAY;
        float[] lead = ahead(prey, tell, 9);
        aim = bearing(handX, handZ, lead[0], lead[1]);
        // Every other hand is dealt half a card across, so last time's gap is this time's card
        float shift = n % 2 == 0 ? 0 : APART / 2;
        for (int i = 0; i < dealt; i++) rays[i] = aim + (i - dealt / 2) * APART + shift;
        for (int i = 0; i < dealt; i++) {
            float dx = sin(rays[i]), dz = cos(rays[i]);
            for (int k = 0; k < flight; k++) {
                float from = 1 + speed * k, to = 1 + speed * (k + 1);
                threats.addUnmarked(new Hit.Lane(handX + dx * from, handZ + dz * from, handX + dx * to,
                        handZ + dz * to, width, -1, 2.5f), t + tell + k, 1);
            }
        }
        if (count("aces") > 0) {
            for (int k = 0; k < aceFlight; k++) {
                float mid = 1 + aceSpeed * (k + 0.5f);
                threats.addUnmarked(new Hit.Rect(handX + sin(aim) * mid, handZ + cos(aim) * mid, 5.5f,
                        aceSpeed / 2 + 0.3f, aim, NECK, 2.8f), t + tell + 10 + k, 1);
            }
        }
    }

    @Override
    protected void step(int t, Frame f) {
        int n = (t - first) / period;
        int since = t - first - n * period;
        boolean going = t >= first && n < volleys;
        if (going && since == 0) {
            deal(t, n);
            f.sound("item.book.page_turn", handX, 2, handZ, 5, 0.6f);
            f.sound("entity.evoker.prepare_attack", handX, 2, handZ, 3, 1.5f);
            f.particle("LARGE_SMOKE", handX, 1.5f, handZ, 25, 0.8f);
        }
        if (!going) {
            hide(f, hand, ace);
            hide(f, cards);
            return;
        }
        put(f, hand, handX, 1.4f + sin(t * 0.2f) * 0.1f, handZ).rotY(aim + PI).scale(smooth(since / 8f));
        int flew = since - tell;
        for (int i = 0; i < dealt; i++) {
            float dx = sin(rays[i]), dz = cos(rays[i]);
            if (since < tell) {
                outline(t, f, new Hit.Lane(handX + dx, handZ + dz, handX + dx * 15, handZ + dz * 15, width, 0, 2),
                        0xF04040);
            }
            float gone = flew < 0 ? 0.6f : 1 + speed * flew + speed / 2;
            Frame.State card = put(f, cards[i], handX + dx * gone, 0, handZ + dz * gone).rotY(rays[i]);
            if (since < 4 || flew >= flight) card.hide();
            else if (flew < 0) card.scale(0.6f);
        }
        int skim = since - tell - 10;
        float along = 1 + aceSpeed * (skim + 0.5f);
        Frame.State top = put(f, ace, handX + sin(aim) * along, 2.0f, handZ + cos(aim) * along).rotY(aim);
        if (count("aces") == 0 || skim < -6 || skim >= aceFlight) top.hide();
        if (flew == 0) f.sound("entity.player.attack.sweep", handX, 1, handZ, 5, 1.4f);
        if (flew >= 0 && flew < flight && t % 2 == 0) {
            float gone = 1 + speed * flew;
            f.particle("CRIT", handX + sin(aim) * gone, 1, handZ + cos(aim) * gone, 6, 1.2f);
        }
        if (count("aces") > 0 && skim == -4) f.sound("item.trident.riptide_1", handX, 2, handZ, 4, 1.5f);
        if (t == first + 2) f.notice("Slip between the cards, then duck the ace", 0xFF8080);
    }

    @Override
    public int immunityTicks() {
        return 8;
    }
}
