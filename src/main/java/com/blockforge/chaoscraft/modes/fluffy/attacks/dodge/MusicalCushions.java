package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Deadly musical chairs. While the music box plays, stand still and it gets you. When it stops, one
 * frilly cushion each drops in among the fart cushions, which burst.
 */
public class MusicalCushions extends DodgeScript {
    private static final float YARD = 8;

    private record Seat(float x, float z) {}

    private static final class Round {
        int stop, check;
        final List<Seat> real = new ArrayList<>();
        final List<Seat> fake = new ArrayList<>();
    }

    private Bone box, lid, dancer, fence;
    private Bone[] cushions, rude;
    private final List<Round> rounds = new ArrayList<>();
    private int count, window, end;

    @Override
    protected void build() {
        count = Math.round(stage.option("rounds"));
        window = Math.max(40, Math.round(54 / stage.speed()));
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            Round round = new Round();
            round.stop = at + 50 + stage.random.nextInt(50);
            round.check = round.stop + Math.max(36, window - i * 3);
            rounds.add(round);
            at = round.check + 16;
        }
        end = at;
        box = bone();
        FluffyShapes.add(box, "magenta_concrete", 0, 0.9f, 0, 2.6f, 1.6f, 2.6f);
        FluffyShapes.add(box, "gold_block", 0, 0.15f, 0, 2.9f, 0.3f, 2.9f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(box, "pink_concrete", side * 1.33f, 0.9f, 0, 0.1f, 0.9f, 1.8f);
            FluffyShapes.add(box, "pink_concrete", 0, 0.9f, side * 1.33f, 1.8f, 0.9f, 0.1f);
        }
        FluffyShapes.add(box, "gold_block", 1.75f, 1.0f, 0, 0.8f, 0.2f, 0.2f);
        FluffyShapes.add(box, "brown_concrete", 2.2f, 1.0f, 0, 0.2f, 0.55f, 0.35f);
        lid = bone();
        FluffyShapes.add(lid, "magenta_concrete", 0, 0.15f, 1.3f, 2.7f, 0.3f, 2.7f);
        FluffyShapes.add(lid, "white_concrete", 0, 0.32f, 1.3f, 1.6f, 0.06f, 1.6f);
        dancer = bone();
        FluffyShapes.bunny(dancer, 1.4f, "white_wool");
        FluffyShapes.disc(dancer, "pink_wool", 0, 0.45f, 0, 0.95f, 0.14f);
        int seats = 4;
        cushions = new Bone[seats];
        rude = new Bone[seats * 2];
        String[] cloth = {"pink_wool", "light_blue_wool", "yellow_wool", "lime_wool"};
        for (int i = 0; i < cushions.length; i++) {
            cushions[i] = bone();
            FluffyShapes.pillow(cushions[i], 0.35f, 1.8f, 1.8f, cloth[i], "white_wool");
            FluffyShapes.ring(cushions[i], "white_wool", 0, 0.45f, 0, 1.25f, 16, 0.25f, 0.2f);
        }
        for (int i = 0; i < rude.length; i++) {
            rude[i] = bone();
            FluffyShapes.disc(rude[i], "brown_wool", 0, 0.3f, 0, 0.95f, 0.45f);
            FluffyShapes.disc(rude[i], "brown_terracotta", 0, 0.62f, 0, 0.6f, 0.2f);
            FluffyShapes.add(rude[i], "brown_terracotta", 0, 0.25f, 1.15f, 0.55f, 0.18f, 0.7f);
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return end + 14;
    }

    private Round round(int t) {
        for (Round round : rounds) if (t <= round.check + 12) return round;
        return null;
    }

    private boolean playing(Round round, int t) {
        return round != null && t >= stage.warn() && t < round.stop;
    }

    /** A free spot a few steps from someone. */
    private Seat place(Actor near, List<Seat> taken, float least, float most) {
        Seat best = new Seat(0, 0);
        for (int tries = 0; tries < 60; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = least + stage.random.nextFloat() * (most - least);
            float x = near.pos.x + sin(a) * r, z = near.pos.z + cos(a) * r;
            if (Math.hypot(x, z) > YARD - 1.3f) continue;
            boolean clear = true;
            for (Seat seat : taken) clear &= Math.hypot(x - seat.x(), z - seat.z()) >= 2.8;
            if (clear) return new Seat(x, z);
            best = new Seat(x, z);
        }
        float out = (float) Math.hypot(near.pos.x, near.pos.z);
        float k = out < 0.1f ? 0 : Math.max(0, out - least) / out;
        return Math.hypot(best.x(), best.z()) > 0 ? best : new Seat(near.pos.x * k, near.pos.z * k + (out < 0.1f ? least : 0));
    }

    private void stop(Round round) {
        List<Seat> taken = new ArrayList<>();
        int players = Math.min(cushions.length, stage.actors.size());
        for (int i = 0; i < players; i++) {
            Seat seat = place(stage.actors.get(i), taken, 3.2f, 5.6f);
            round.real.add(seat);
            taken.add(seat);
        }
        for (int i = 0; i < players * 2; i++) {
            Seat seat = place(stage.actors.get(i % players), taken, 2.6f, 5.6f);
            round.fake.add(seat);
            taken.add(seat);
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        Round round = round(t);
        for (Round each : rounds) if (t == each.stop) stop(each);
        boolean music = playing(round, t);
        float rise = smooth(t / 16f);
        float drop = -3.5f * (1 - rise);
        f.bone(box).at(0, drop, 0);
        float open = music ? smooth((t - stage.warn()) / 8f) : round != null && t >= round.stop ? 0 : 0.2f;
        f.bone(lid).at(0, 1.75f + drop, -1.3f).rotX(-1.9f * open);
        f.bone(dancer).at(0, (music ? 1.8f : 1.1f) + drop + (music ? Math.abs(sin(t * 0.3)) * 0.25f : 0), 0)
                .rotY(music ? t * 0.18 : 0).scale(open > 0.3f ? 1 : 0.4f);

        if (music) {
            f.hit(new Hit.Idle(0, 0, 10));
            if (t % 5 == 0) {
                int[] tune = {0, 4, 7, 4, 9, 7, 4, 2, 0, 2, 4, 7};
                float pitch = (float) Math.pow(2, (tune[(t / 5) % tune.length] - 6) / 12.0);
                f.sound("block.note_block.chime", 0, 2, 0, 3f, pitch);
                f.particle("NOTE", sin(t * 0.4) * 1.5f, 3.4f, cos(t * 0.4) * 1.5f, 2, 0.3f);
            }
            if (t == stage.warn()) f.notice("Dance! Don't stop moving", 0xFF77EE);
        }
        if (round != null && t == round.stop) {
            f.sound("block.note_block.didgeridoo", 0, 2, 0, 3f, 0.5f);
            f.notice("MUSIC OFF: grab a frilly cushion!", 0xFFEE33);
        }

        int seats = 0, rudes = 0;
        if (round != null && t >= round.stop) {
            int age = t - round.stop;
            float fall = 6 * (1 - smooth(age / 10f));
            for (Seat seat : round.real) {
                f.bone(cushions[seats++]).at(seat.x(), fall, seat.z()).rotY(sin(age * 0.2) * 0.1f);
                if (age % 4 == 0 && t < round.check) f.dust(0xFFFFFF, seat.x(), 1.4f, seat.z(), 3, 0.3f, 1.3f);
            }
            for (Seat seat : round.fake) {
                Frame.State pad = f.bone(rude[rudes++]).at(seat.x(), fall, seat.z()).rotY(seat.x());
                if (t > round.check - 10 && t <= round.check) {
                    pad.scale(1 + (10 - (round.check - t)) * 0.06f);
                    pad.danger();
                }
                if (t >= round.check) pad.scale(1.6f, 0.2f, 1.6f);
                if (t >= round.check && t <= round.check + 2) f.hit(new Hit.Circle(seat.x(), seat.z(), 1.5f, 0, 2));
                if (t == round.check) {
                    f.sound("entity.puffer_fish.blow_out", seat.x(), 0, seat.z(), 3f, 0.5f);
                    f.particle("SNEEZE", seat.x(), 0.6f, seat.z(), 30, 1.1f);
                    f.dust(0x8A6A3A, seat.x(), 0.6f, seat.z(), 30, 1.3f, 1.8f);
                }
            }
            // Whoever is not sitting on a cushion of their own when time is up
            if (t >= round.check && t <= round.check + 1) {
                for (int i = 0; i < stage.actors.size(); i++) {
                    Actor actor = stage.actors.get(i);
                    boolean sitting = false;
                    for (Seat seat : round.real) {
                        if (actor.distanceXZ(seat.x(), seat.z()) > 1.2f) continue;
                        boolean nearest = true;
                        for (Actor other : stage.actors) {
                            if (other != actor && other.distanceXZ(seat.x(), seat.z()) < actor.distanceXZ(seat.x(), seat.z())) {
                                nearest = false;
                            }
                        }
                        sitting |= nearest;
                    }
                    if (!sitting) f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.01f, 0, 3));
                }
            }
            if (t < round.check && (round.check - t) % 10 == 0) {
                f.sound("block.note_block.hat", 0, 2, 0, 3f, 2f - (round.check - t) / 50f);
            }
            if (t == round.check) f.sound("block.wool.fall", 0, 1, 0, 3f, 0.8f);
        }
        for (int i = seats; i < cushions.length; i++) f.bone(cushions[i]).hide();
        for (int i = rudes; i < rude.length; i++) f.bone(rude[i]).hide();
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Round round = round(t);
        if (round == null) return Coach.NONE;
        int i = Math.max(0, stage.actors.indexOf(me));
        if (t >= round.stop && !round.real.isEmpty()) {
            Seat seat = round.real.get(i % round.real.size());
            return Coach.go(seat.x(), seat.z(), "Sit on your cushion!");
        }
        // Keep shuffling round in a little circle
        double a = t * 0.12 + i * 2;
        float x = me.pos.x + sin(a) * 1.5f, z = me.pos.z + cos(a) * 1.5f;
        float out = (float) Math.hypot(x, z);
        if (out > 4) {
            x *= 4 / out;
            z *= 4 / out;
        }
        return Coach.go(x, z, "Keep dancing!");
    }
}
