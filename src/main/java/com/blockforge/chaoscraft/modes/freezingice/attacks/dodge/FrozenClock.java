package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * You stand in the middle of a frozen clock. When it strikes, only one numeral is safe: count the
 * chimes, or read where the hand stops, or (when time runs backwards) stand opposite it.
 */
public class FrozenClock extends DodgeScript {
    private static final float SAFE = 1.7f;
    private static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"};

    private enum Kind { CHIMES, HAND, BACKWARDS }
    private record Round(Kind kind, int start, int shown, int safe, int reveal, int strike) {}

    private Round[] rounds;
    private float radius;
    private int chimeGap;
    private Bone face, hourHand, minuteHand, bell;
    private final Bone[] spikes = new Bone[12];

    @Override
    protected void build() {
        radius = 6 * clamp(stage.size(), 0.8f, 1.25f);
        float speed = stage.speed();
        chimeGap = Math.max(5, Math.round(9 / speed));
        rounds = new Round[Math.round(stage.option("rounds"))];
        int at = stage.warn();
        float px = 0, pz = 0;
        int last = 0;
        for (int i = 0; i < rounds.length; i++) {
            Kind kind = i < 3 ? Kind.values()[i] : Kind.values()[stage.random.nextInt(3)];
            int shown, safe;
            do {
                shown = kind == Kind.CHIMES ? 2 + stage.random.nextInt(5) : 1 + stage.random.nextInt(12);
                safe = kind == Kind.BACKWARDS ? (shown + 5) % 12 + 1 : shown;
            } while (safe == last);
            last = safe;
            int reveal = at + (kind == Kind.CHIMES ? shown * chimeGap + 4 : Math.max(18, Math.round(30 / speed)));
            // Always long enough to run there from wherever the last numeral left you
            float far = i == 0 ? radius + 4.5f : length(x(safe) - px, z(safe) - pz);
            int move = Math.max((int) Math.ceil(far / 0.24f) + 14, Math.round(46 / speed));
            rounds[i] = new Round(kind, at, shown, safe, reveal, reveal + move);
            px = x(safe);
            pz = z(safe);
            at = reveal + move + 18;
        }

        face = bone();
        ring(face, "packed_ice", radius + 1.3f, 48, 0.45f, 0.14f, 0.07f);
        ring(face, "blue_ice", radius - 1.2f, 40, 0.18f, 0.08f, 0.04f);
        for (int hour = 1; hour <= 12; hour++) numeral(hour);
        for (int i = 0; i < 60; i++) {
            if (i % 5 == 0) continue;
            double a = Math.PI * 2 * i / 60;
            box(face, "light_blue_concrete", sin(a) * (radius + 0.9f), 0.06f, cos(a) * (radius + 0.9f),
                    0.1f, 0.08f, 0.35f).rotY(a);
        }
        hourHand = hand("blue_ice", radius * 0.6f, 0.42f);
        minuteHand = hand("light_blue_concrete", radius * 0.85f, 0.2f);
        // A bell in a little frozen arch that swings once for every chime
        Bone arch = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(arch, "packed_ice", side * 1.2f, 2.2f, radius + 3, 0.5f, 4.4f, 0.5f);
        }
        box(arch, "packed_ice", 0, 4.6f, radius + 3, 3.2f, 0.4f, 0.6f);
        icicle(arch, -0.9f, 4.4f, radius + 3, 0.9f, 0.25f);
        icicle(arch, 0.9f, 4.4f, radius + 3, 0.7f, 0.2f);
        bell = bone();
        box(bell, "gold_block", 0, -0.35f, 0, 0.6f, 0.5f, 0.6f);
        box(bell, "gold_block", 0, -0.75f, 0, 0.95f, 0.35f, 0.95f);
        box(bell, "raw_gold_block", 0, -1.05f, 0, 0.25f, 0.3f, 0.25f);
        for (int i = 0; i < 12; i++) {
            spikes[i] = bone();
            cluster(spikes[i], x(i + 1), z(i + 1), 2.2f, 0.9f);
        }
    }

    /** 12 is straight ahead and 3 is on your right. */
    private float angle(int hour) {
        return (float) (-hour * Math.PI / 6);
    }

    private float x(int hour) {
        return sin(angle(hour)) * radius;
    }

    private float z(int hour) {
        return cos(angle(hour)) * radius;
    }

    private Bone hand(String block, float reach, float width) {
        Bone hand = bone();
        box(hand, block, 0, 0, reach / 2, width, 0.12f, reach);
        box(hand, block, 0, 0, reach, width * 2.2f, 0.12f, width * 2.2f).rotY(Math.PI / 4);
        box(hand, "packed_ice", 0, 0.05f, -0.5f, width * 1.4f, 0.12f, 1);
        orb(hand, "iron_block", 0, 0.05f, 0, 0.35f);
        return hand;
    }

    /** Roman numerals laid flat, readable from the middle of the face. */
    private void numeral(int hour) {
        String text = NUMERALS[hour - 1];
        float total = -0.14f;
        for (char c : text.toCharArray()) total += (c == 'I' ? 0.2f : 0.6f) + 0.14f;
        float at = -total / 2;
        float turn = angle(hour) + (float) Math.PI;
        for (char c : text.toCharArray()) {
            float w = c == 'I' ? 0.2f : 0.6f;
            if (c == 'I') {
                stroke(hour, turn, at + 0.1f, -0.6f, at + 0.1f, 0.6f);
            } else if (c == 'V') {
                stroke(hour, turn, at, 0.6f, at + w / 2, -0.6f);
                stroke(hour, turn, at + w / 2, -0.6f, at + w, 0.6f);
            } else {
                stroke(hour, turn, at, -0.6f, at + w, 0.6f);
                stroke(hour, turn, at, 0.6f, at + w, -0.6f);
            }
            at += w + 0.14f;
        }
    }

    private void stroke(int hour, float turn, float u1, float v1, float u2, float v2) {
        float mu = (u1 + u2) / 2, mv = (v1 + v2) / 2;
        float du = u2 - u1, dv = v2 - v1;
        float cx = x(hour) + mu * cos(turn) - mv * sin(turn);
        float cz = z(hour) - mu * sin(turn) - mv * cos(turn);
        box(face, "blue_ice", cx, 0.12f, cz, length(du, dv), 0.1f, 0.17f).rotY(Math.atan2(dv, du)).rotY(turn);
    }

    @Override
    public int duration() {
        return rounds[rounds.length - 1].strike + 24;
    }

    private Round current(int t) {
        for (Round round : rounds) {
            if (t < round.strike + 14) return round;
        }
        return rounds[rounds.length - 1];
    }

    @Override
    public Fence fence(int t) {
        return null;
    }

    @Override
    protected void frame(int t, Frame f) {
        Round round = current(t);
        float rise = smooth(t / 20f);
        f.bone(face).at(0, -0.3f * (1 - rise), 0).scale(0.2f + 0.8f * rise, 1, 0.2f + 0.8f * rise);

        float hour = 0;
        float minute = t * 0.02f;
        int into = t - round.start;
        if (into >= 0 && round.kind == Kind.CHIMES) {
            if (t < round.reveal) minute = into * 0.35f * stage.speed();
        } else if (into >= 0) {
            float spin = smooth((t - round.start) / (float) Math.max(1, round.reveal - round.start));
            float way = round.kind == Kind.BACKWARDS ? 1 : -1;
            hour = angle(round.shown) + way * (float) (Math.PI * 4) * (1 - spin);
            minute = way * -into * 0.2f * (1 - spin);
        }
        f.bone(hourHand).at(0, 0.2f, 0).rotY(hour);
        f.bone(minuteHand).at(0, 0.3f, 0).rotY(minute);

        float swing = 0;
        if (into >= 0 && t < round.reveal) {
            if (round.kind == Kind.CHIMES) {
                int chime = into / chimeGap;
                if (chime < round.shown) {
                    swing = sin((into % chimeGap) / (float) chimeGap * Math.PI * 2) * 0.6f;
                    if (into % chimeGap == 0) {
                        f.sound("block.bell.use", 0, 3, radius + 3, 3f, 0.8f);
                        f.particle("NOTE", 0, 4.9f, radius + 3, 3, 0.5f);
                    }
                }
            } else if (into % 4 == 0) {
                f.sound(round.kind == Kind.BACKWARDS ? "block.note_block.snare" : "block.note_block.hat",
                        0, 1, 0, 2f, round.kind == Kind.BACKWARDS ? 0.6f : 1.6f);
            }
        }
        f.bone(bell).at(0, 4.4f, radius + 3).rotZ(swing);

        if (t == round.start) {
            f.notice(round.kind == Kind.CHIMES ? "Count the chimes" : round.kind == Kind.HAND
                    ? "Watch where the hand stops" : "Time runs backwards: stand OPPOSITE the hand", 0x9FE8FF);
        }
        if (t == round.reveal) {
            f.sound("block.note_block.basedrum", 0, 1, 0, 3f, 0.5f);
            if (round.kind != Kind.CHIMES) f.sound("block.anvil.place", 0, 1, 0, 1f, 0.6f);
        }
        if (t >= round.reveal && t < round.strike && t % 4 == 0) {
            frost(f, 0, 0.6f, 0, 8, radius * 0.6f);
            if (round.strike - t < 16) f.sound("block.amethyst_block.chime", 0, 1, 0, 2f, 2f - (round.strike - t) / 16f);
        }

        boolean striking = t >= round.strike && t < round.strike + 12;
        for (int i = 0; i < 12; i++) {
            Frame.State state = f.bone(spikes[i]);
            if (!striking || i + 1 == round.safe) state.hide();
            else state.at(0, -2.4f * (1 - smooth((t - round.strike + 1) / 3f)), 0);
        }
        if (t == round.strike) {
            f.sound("block.bell.resonate", 0, 2, 0, 3f, 0.6f);
            for (int hourAt = 1; hourAt <= 12; hourAt += 2) {
                if (hourAt != round.safe) shatter(f, x(hourAt), 0.8f, z(hourAt));
            }
            chill(f, 3, 0, 0, radius + 4);
        }
        if (t >= round.strike && t < round.strike + 3) {
            f.hit(Hit.outside(x(round.safe), z(round.safe), SAFE, 0, 4));
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round round = current(t);
        if (t < round.reveal) {
            return new Coach(null, null, false, false, false,
                    round.kind == Kind.CHIMES ? "Count the chimes" : "Watch the hand");
        }
        return Coach.run(x(round.safe), z(round.safe), "Stand on " + NUMERALS[round.safe - 1]);
    }
}
