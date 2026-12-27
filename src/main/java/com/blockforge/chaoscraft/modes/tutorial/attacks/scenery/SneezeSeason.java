package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.*;

/**
 * Hay fever on the playing field. Giant dandelions sprout and everyone gets a bubble: get it clear of
 * the dandelions and of each other, and keep it there until the big ACHOO has passed.
 */
class SneezeSeason extends ToyJob {
    private static final float YARD = 13f;
    private static final float EDGE = 10.8f;
    private static final float PUFF = 1.3f;
    private static final int BUBBLES = 8;

    private Bone meadow;
    private Bone[] puffs, green, red;
    private int count, rounds, round, hold, gap, progress, sneezedAt = -100, movedAt;
    private float bubble;
    private float[][] from, spots;
    private final Map<UUID, float[]> places = new HashMap<>();
    private final Map<UUID, Integer> charge = new HashMap<>();
    private final List<float[]> pollen = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("puffs"));
        rounds = Math.round(stage.option("rounds"));
        bubble = stage.option("bubble");
        hold = beat(stage.option("hold-ticks"), 30);
        gap = beat(52, 36);
        spots = layout();
        from = spots;

        meadow = bone();
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            float r = YARD - 1.2f + (i % 2) * 0.5f;
            meadow.add(Toy.box(i % 3 == 0 ? "dandelion" : i % 3 == 1 ? "poppy" : "oxeye_daisy",
                    sin(a) * r, 0.45f, cos(a) * r, 0.9f, 0.9f, 0.9f));
        }
        puffs = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone puff = bone();
            puff.add(Toy.beam("lime_concrete", 0, 0, 0, 0.15f, 2.2f, 0, 0.22f));
            puff.add(Toy.box("green_concrete", 0.45f, 0.5f, 0, 0.9f, 0.1f, 0.35f).rotZ(0.5));
            puff.add(Toy.box("green_concrete", -0.45f, 0.8f, 0, 0.9f, 0.1f, 0.35f).rotZ(-0.6));
            for (Part part : Shapes.sphere("white_stained_glass", 1.0f, 18)) {
                part.center.add(0.15f, 2.8f, 0);
                puff.add(part.ghost());
            }
            Toy.ball(puff, "white_wool", 0.15f, 2.8f, 0, 0.45f);
            Toy.ball(puff, "yellow_wool", 0.15f, 2.8f, 0, 0.2f);
            puffs[i] = puff;
        }
        green = new Bone[BUBBLES];
        red = new Bone[BUBBLES];
        for (int i = 0; i < BUBBLES; i++) {
            green[i] = bone();
            Toy.ring(green[i], "lime_concrete", 0, 0.1f, 0, bubble, 14, 0.16f, 0.08f);
            red[i] = bone();
            Toy.ring(red[i], "red_concrete", 0, 0.1f, 0, bubble, 14, 0.16f, 0.08f);
        }
    }

    /** A scatter of dandelions with room left for everyone, one of them right in the middle. */
    private float[][] layout() {
        int people = Math.max(2, Math.min(8, stage.actors.size()));
        for (int attempt = 0; attempt < 60; attempt++) {
            float[][] made = new float[count][];
            made[0] = new float[]{stage.random.nextFloat() * 1.6f - 0.8f, 0.8f + stage.random.nextFloat()};
            for (int i = 1; i < count; i++) {
                double a = Math.PI * 2 * (i - 1) / (count - 1) + stage.random.nextDouble() * 0.8;
                float r = 3.6f + stage.random.nextFloat() * 4.6f;
                made[i] = new float[]{sin(a) * r, cos(a) * r};
            }
            if (seats(made, people, 0.5f).size() >= people) return made;
        }
        float[][] made = new float[count][];
        made[0] = new float[]{0, 1};
        for (int i = 1; i < count; i++) {
            double a = Math.PI * 2 * (i - 1) / (count - 1);
            made[i] = new float[]{sin(a) * 4, cos(a) * 4};
        }
        return made;
    }

    /** Spots that would satisfy that many people at once. */
    private List<float[]> seats(float[][] dandelions, int people, float margin) {
        List<float[]> chosen = new ArrayList<>();
        for (int p = 0; p < people; p++) {
            Actor actor = p < stage.actors.size() ? stage.actors.get(p) : stage.target;
            float[] best = null;
            float near = Float.MAX_VALUE;
            for (float x = -EDGE; x <= EDGE; x += 0.8f) {
                for (float z = -EDGE; z <= EDGE; z += 0.8f) {
                    if (Math.hypot(x, z) > EDGE - 0.4f || !free(dandelions, x, z, margin)) continue;
                    boolean apart = true;
                    for (float[] other : chosen) apart &= Math.hypot(x - other[0], z - other[1]) >= bubble * 2 + margin * 2;
                    float away = actor.distanceXZ(x, z);
                    if (apart && away < near) {
                        near = away;
                        best = new float[]{x, z};
                    }
                }
            }
            if (best == null) break;
            chosen.add(best);
        }
        return chosen;
    }

    private boolean free(float[][] dandelions, float x, float z, float margin) {
        for (float[] d : dandelions) {
            if (Math.hypot(x - d[0], z - d[1]) < bubble + PUFF + margin) return false;
        }
        return true;
    }

    private boolean clear(Actor actor) {
        if (Math.hypot(actor.pos.x, actor.pos.z) > EDGE || !free(spots, actor.pos.x, actor.pos.z, 0)) return false;
        for (Actor other : stage.actors) {
            if (other != actor && actor.distanceXZ(other.pos.x, other.pos.z) < bubble * 2) return false;
        }
        return true;
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return Math.round(rounds * (stage.option("hold-ticks") + 170)) + 100;
    }

    @Override
    protected String task() {
        return "Spread out, clear of the dandelions";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() + 20 && (t - stage.warn() - 20) % gap == 0) {
            float[] d = spots[stage.random.nextInt(count)];
            Actor p = stage.actors.get(stage.random.nextInt(stage.actors.size()));
            float dx = p.pos.x - d[0];
            float dz = p.pos.z - d[1];
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            pollen.add(new float[]{d[0], d[1], dx / length, dz / length, t + 24});
        }
        if (t < Math.max(stage.warn(), movedAt + 24)) return;
        // Everyone fills their own bubble; it only stalls while they are too close to something.
        boolean all = true;
        int least = hold;
        for (Actor actor : stage.actors) {
            boolean ok = clear(actor);
            int mine = Math.min(hold, charge.getOrDefault(actor.id, 0) + (ok ? 1 : 0));
            charge.put(actor.id, mine);
            least = Math.min(least, mine);
            all &= ok;
        }
        progress = least;
        if (all && least >= hold) {
            charge.clear();
            progress = 0;
            round++;
            sneezedAt = t;
            if (round < rounds) {
                from = spots;
                spots = layout();
                movedAt = t;
                places.clear();
            }
        }
    }

    private float speed() {
        return 0.21f * stage.speed();
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] p : pollen) {
            float d = (t - p[4]) * speed();
            if (d >= 0 && d < 16) hits.add(new Hit.Circle(p[0] + p[2] * d, p[1] + p[3] * d, 0.9f, 0, 2.4f));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(meadow).at(0, -down * 0.3f, 0);
        float move = smooth((t - movedAt) / 22f);
        boolean building = t > deadline() - 40 && !succeeded();
        for (int i = 0; i < count; i++) {
            float x = lerp(from[i][0], spots[i][0], move);
            float z = lerp(from[i][1], spots[i][1], move);
            float hop = move < 1 ? sin(Math.PI * move) * 3 : 0;
            float puffed = building ? 1 + (t - deadline() + 40) / 100f : 1;
            f.bone(puffs[i]).at(x, hop - down * 1.2f, z).rotY(i * 1.7 + sin(t * 0.05 + i) * 0.2).rotZ(sin(t * 0.08 + i) * 0.04)
                    .scale(puffed, 1, puffed);
            if (!succeeded() && t % 12 == i % 12) f.particle("END_ROD", x, 3, z, 1, 0.8f);
            if (!succeeded() && t % 10 == 0) f.warn(new Hit.Circle(x, z, PUFF, 0, 3), 0xF0E060);
        }
        int shown = 0;
        for (Actor actor : stage.actors) {
            if (shown >= BUBBLES || succeeded() || t >= deadline()) break;
            boolean ok = clear(actor);
            f.bone(ok ? green[shown] : red[shown]).at(actor.pos.x, 0, actor.pos.z);
            f.bone(ok ? red[shown] : green[shown]).hide();
            shown++;
        }
        for (int i = shown; i < BUBBLES; i++) hide(f, green[i], red[i]);
        if (!succeeded() && progress > 0 && progress % 10 == 0) {
            f.sound("block.note_block.chime", 0, 2, 0, 3f, 0.8f + progress / (float) hold);
        }
        for (float[] p : pollen) {
            float d = (t - p[4]) * speed();
            if (succeeded() || d > 16) continue;
            if (d < 0) {
                if (t % 4 == 0) {
                    f.warn(new Hit.Lane(p[0], p[1], p[0] + p[2] * 12, p[1] + p[3] * 12, 1.8f, 0, 2.4f), 0xF0E060);
                    f.particle("SNEEZE", p[0], 2.8f, p[1], 6, 0.5f);
                }
                continue;
            }
            float x = p[0] + p[2] * d;
            float z = p[1] + p[3] * d;
            f.dust(0xF0E040, x, 1.2f, z, 6, 0.5f, 2.2f);
            f.particle("SNEEZE", x, 1.2f, z, 2, 0.4f);
        }
        if (t == 2) f.sound("block.grass.break", 0, 1, 0, 3f, 0.6f);
        if (t == sneezedAt && sneezedAt > 0) {
            f.sound("entity.generic.explode", 0, 3, 0, 2f, 1.9f);
            f.sound("entity.player.burp", 0, 3, 0, 3f, 1.6f);
            f.notice(succeeded() ? "Bless you! All clear" : "ACHOO! Now move again", 0x80FF80);
            for (float[] d : from) {
                f.particle("CLOUD", d[0], 2.8f, d[1], 30, 1.4f);
                f.particle("SNEEZE", d[0], 2.8f, d[1], 30, 2f);
            }
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] place = places.get(me.id);
        if (place == null) {
            List<float[]> chosen = seats(spots, stage.actors.size(), 0.5f);
            for (int i = 0; i < chosen.size(); i++) places.put(stage.actors.get(i).id, chosen.get(i));
            place = places.get(me.id);
        }
        return place == null ? Coach.NONE : Coach.run(place[0], place[1], "Find your own clear space");
    }
}
