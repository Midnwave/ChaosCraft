package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on boss fights, with a cardboard dragon on a cart. It breathes, slams its tail or stomps,
 * then rests with its heart hatch open: dodge first, punch in the opening, back off again.
 */
class BossOpenings extends LessonJob {
    private static final float DEN = 9f;
    private static final float HATCH = 8.4f;
    private static final int BREATH = 0, TAIL = 1, STOMP = 2;

    private Bone body, head, hatch, door, tail;
    private final Tasks.WeakPoints heart = new Tasks.WeakPoints();
    private int tell, open, cycle, move = BREATH, began = -1000, first;
    private float aimX, aimZ;

    @Override
    protected void make() {
        tell = beat(36, 30);
        open = beat(stage.option("opening-ticks"), 36);
        heart.add("heart", 0, 1.5f, HATCH, 0.8f, Math.round(stage.option("heart-hits")));
        first = stage.random.nextInt(3);

        body = bone();
        body.add(School.box("lime_concrete", 0, 2.1f, 0, 4.2f, 2.6f, 0.3f));
        body.add(School.box("yellow_concrete", 0, 1.6f, -0.17f, 2.4f, 1.5f, 0.06f));
        body.add(School.box("lime_concrete", 1.3f, 4.0f, 0, 0.9f, 2.0f, 0.28f));
        for (int k = 0; k < 4; k++) {
            body.add(School.box("orange_concrete", -1.5f + k, 3.6f, 0.05f, 0.5f, 0.5f, 0.2f).rotZ(Math.PI / 4));
        }
        for (int side = -1; side <= 1; side += 2) {
            body.add(School.box("green_concrete", side * 3.0f, 3.4f, 0.25f, 2.4f, 1.6f, 0.12f).rotZ(side * 0.5));
            body.add(School.box("black_concrete", side * 1.6f, 0.45f, -0.3f, 0.9f, 0.9f, 0.3f));
            body.add(School.box("black_concrete", side * 1.6f, 0.45f, -0.3f, 0.89f, 0.89f, 0.29f).rotZ(Math.PI / 4));
        }
        body.add(School.box("spruce_planks", 0, 0.75f, 0.1f, 4.6f, 0.25f, 0.9f));
        head = bone();
        head.add(School.box("lime_concrete", 0, 0, 0, 1.8f, 1.3f, 0.5f));
        head.add(School.box("lime_concrete", 0, -0.35f, -0.5f, 1.2f, 0.5f, 0.6f));
        head.add(School.box("red_concrete", 0, -0.65f, -0.5f, 1.0f, 0.12f, 0.55f));
        for (int side = -1; side <= 1; side += 2) {
            head.add(School.box("white_concrete", side * 0.45f, 0.25f, -0.28f, 0.45f, 0.45f, 0.06f));
            head.add(School.box("black_concrete", side * 0.45f, 0.22f, -0.33f, 0.2f, 0.2f, 0.04f));
            head.add(School.box("orange_concrete", side * 0.6f, 0.95f, 0, 0.3f, 0.7f, 0.2f).rotZ(-side * 0.4));
            head.add(School.box("white_concrete", side * 0.35f, -0.72f, -0.78f, 0.18f, 0.24f, 0.1f));
        }
        hatch = bone();
        hatch.add(School.box("red_concrete", 0, 0, 0, 0.9f, 0.9f, 0.12f).glow(0xFF4040));
        hatch.add(School.box("red_concrete", 0, 0, -0.01f, 0.9f, 0.9f, 0.1f).rotZ(Math.PI / 4));
        door = bone();
        door.add(School.box("spruce_trapdoor[half=top,open=true]", 0, 0, 0, 1.3f, 1.3f, 0.2f));
        door.add(School.box("iron_block", 0.4f, 0, -0.14f, 0.14f, 0.14f, 0.08f));
        tail = bone();
        for (int i = 0; i < 6; i++) {
            tail.add(School.box(i % 2 == 0 ? "lime_concrete" : "green_concrete", 0, 0, -i * 1.2f - 0.6f,
                    1.2f - i * 0.12f, 0.5f - i * 0.04f, 1.25f));
        }
        tail.add(School.box("orange_concrete", 0, 0, -7.6f, 0.9f, 0.3f, 0.9f).rotY(Math.PI / 4));
    }

    private int length() {
        return tell + 30 + open;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        int hits = Math.round(stage.option("heart-hits"));
        return (hits / 4 + 2) * (Math.round(stage.option("opening-ticks")) + 66);
    }

    @Override
    protected String task() {
        return "Lesson: bosses. Strike when the hatch opens";
    }

    private boolean opened(int t) {
        int into = t - began;
        return into >= tell + 16 && into < tell + 16 + open;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || (t - stage.warn()) % length() != 0) return;
        began = t;
        cycle = (t - stage.warn()) / length();
        move = (first + cycle) % 3;
        aimX = stage.target.pos.x;
        aimZ = stage.target.pos.z;
        String[] tells = {"It takes a deep breath: get to the side", "Its tail rises: step off the line",
                "It lifts a foot: jump the ring"};
        f.notice(tells[move], 0xFFB020);
        f.sound(move == BREATH ? "entity.ender_dragon.growl" : move == TAIL ? "entity.phantom.swoop"
                : "entity.ravager.roar", 0, 3, DEN, 2f, 1.2f);
    }

    private float heading() {
        return (float) Math.atan2(aimX, aimZ - DEN);
    }

    @Override
    protected List<Hit> hazards(int t) {
        int into = t - began - tell;
        List<Hit> hits = new ArrayList<>();
        if (into < 0 || began < 0) return hits;
        if (move == BREATH && into < 10) {
            float a = heading();
            float half = fit(0.42f);
            hits.add(new Hit.Sector(0, DEN, 0, 15, a - half, a + half, 0, 3));
        } else if (move == TAIL && into < 4) {
            hits.add(new Hit.Lane(aimX, -11, aimX, DEN - 0.5f, fit(2.2f), 0, 2.5f));
        } else if (move == STOMP && into * 0.35f * stage.speed() <= 17) {
            hits.add(new Hit.Ring(0, DEN, 1 + into * 0.35f * stage.speed(), 0.5f, 0, 0.5f));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (opened(now)) heart.strike(id, now);
    }

    @Override
    protected boolean done() {
        return heart.allBroken();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        int into = t - began;
        boolean live = running(t) && began >= 0;
        float rear = live && into < tell ? smooth(into / (float) tell) : 0;
        float shake = t - began >= 0 && opened(t) ? 0 : sin(t * 0.08) * 0.05f;
        if (succeeded()) {
            float flop = smooth((t - succeededAt()) / 20f);
            f.bone(body).at(0, -flop * 0.6f, DEN).rotX(flop * 1.3);
            f.bone(head).at(1.3f, 5.3f - flop * 4.7f, DEN + flop * 2);
            hide(f, hatch, door, tail);
        } else {
            f.bone(body).at(0, -down, DEN).rotZ(shake);
            float a = move == BREATH && live ? wrap(heading() - Math.PI) * 0.6f : 0;
            f.bone(head).at(1.3f, 5.3f + rear * 0.7f - down, DEN - 0.2f).rotY(a).rotX(-rear * 0.35f);
            boolean ajar = live && opened(t);
            if (ajar) f.bone(hatch).at(0, 1.5f - down, HATCH + 0.2f).scale(1 + sin(t * 0.5) * 0.12f);
            else hide(f, hatch);
            float swing = ajar ? smooth((into - tell - 16) / 6f) : 0;
            f.bone(door).at(-swing * 1.25f, 1.5f - down, HATCH + 0.12f);
            boolean tailing = live && move == TAIL && into < tell + 12;
            if (tailing) {
                float up = into < tell ? smooth(into / 12f) * 3.2f : Math.max(0.3f, 3.2f - (into - tell) * 1.6f);
                f.bone(tail).at(aimX, up, DEN - 0.8f);
            } else {
                hide(f, tail);
            }
        }
        if (live && opened(t)) {
            heart.declare(f);
            if (into == tell + 16) f.sound("block.wooden_trapdoor.open", 0, 1.5f, HATCH, 3f, 0.8f);
            if (t % 5 == 0) f.particle("HEART", 0, 2.4f, HATCH - 0.3f, 2, 0.4f);
        }
        if (live && into >= tell && into < tell + 10) {
            if (move == BREATH && t % 2 == 0) {
                for (int i = 1; i <= 5; i++) {
                    float r = i * 2.4f;
                    f.particle("FLAME", sin(heading()) * r, 1.2f, DEN + cos(heading()) * r, 8, 0.4f + i * 0.15f);
                }
            }
            if (into == tell) {
                if (move == TAIL) {
                    f.sound("item.mace.smash_ground_heavy", aimX, 0.5f, aimZ, 3f, 0.9f);
                    for (int i = -4; i <= 4; i++) f.particle("EXPLOSION", aimX, 0.3f, i * 2f, 1, 0.3f);
                } else if (move == STOMP) {
                    f.sound("entity.warden.attack_impact", 0, 1, DEN, 3f, 0.7f);
                }
            }
        }
        if (live && move == STOMP && into >= tell) {
            float r = 1 + (into - tell) * 0.35f * stage.speed();
            if (r <= 17 && t % 2 == 0) {
                for (int i = 0; i < 40; i++) {
                    Vector3f at = new Vector3f(sin(i * Math.PI / 20) * r, 0.25f, DEN + cos(i * Math.PI / 20) * r);
                    if (Math.hypot(at.x, at.z) <= 12) f.dust(0xD0A060, at.x, at.y, at.z, 1, 0, 1.4f);
                }
            }
        }
        if (passed(t)) {
            f.notice("Boss beaten! Wait for the opening, every time", GOOD);
            f.sound("entity.ender_dragon.hurt", 0, 3, DEN, 2f, 1.6f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int into = t - began;
        Coach go = Coach.run(0, 5.2f, "Watch what it does next").lookingAt(0, DEN);
        return began >= 0 && into >= tell + 16 && into < tell + 16 + open && me.distanceXZ(0, HATCH) <= 4f
                ? go.striking("heart") : go;
    }
}
