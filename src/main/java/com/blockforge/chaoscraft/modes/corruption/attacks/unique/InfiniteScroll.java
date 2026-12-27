package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The feed scrolls forever and drags you toward the bottom of it, where things are deleted. Walk against it
 * and get past every post: hop the low ones, duck the high ones, slip through the gates. The green cookies
 * are antivirus.
 */
public class InfiniteScroll extends DodgeScript {
    private static final float HX = 4.5f, HZ = 7.5f;
    private static final float SPAWN = 10;
    private static final float DOOR = 1.4f;
    private static final int LOW = 0, HIGH = 1, GATE = 2;

    private int count, interval, start;
    private float speed, drag;
    private int[] kind;
    private float[] door;
    private float[][] cookie;
    private boolean[] eaten;
    private Bone[] lows, highs, lefts, rights, cookies, stripes;
    private Bone bin;

    @Override
    protected void build() {
        count = Math.round(stage.option("posts"));
        speed = stage.option("scroll-speed") * stage.speed();
        drag = stage.option("drag");
        interval = Math.max(24, Math.round(36 / stage.speed()));
        start = Math.max(4, stage.warn() - 10);
        kind = new int[count];
        door = new float[count];
        cookie = new float[count][];
        eaten = new boolean[count];
        float last = 0;
        for (int i = 0; i < count; i++) {
            kind[i] = i == 0 ? GATE : stage.random.nextInt(3);
            if (kind[i] == GATE) {
                float next = last;
                for (int tries = 0; tries < 20 && (Math.abs(next - last) < 2 || Math.abs(next - last) > 4); tries++) {
                    next = (stage.random.nextFloat() - 0.5f) * 5.6f;
                }
                door[i] = next;
                last = next;
            }
            if (i % 2 == 1) cookie[i] = new float[]{(stage.random.nextFloat() - 0.5f) * 7};
        }
        lows = new Bone[5];
        highs = new Bone[5];
        lefts = new Bone[5];
        rights = new Bone[5];
        cookies = new Bone[3];
        for (int i = 0; i < 5; i++) {
            lows[i] = bone();
            lows[i].add(Sys.box("magenta_concrete", 0, 0.28f, 0, HX * 2, 0.42f, 0.4f));
            highs[i] = bone();
            highs[i].add(Sys.box("cyan_concrete", 0, 1.9f, 0, HX * 2, 0.45f, 0.4f));
            highs[i].add(Sys.box("white_concrete", -2.6f, 2.35f, 0, 2f, 0.4f, 0.2f));
            highs[i].add(Sys.box("light_gray_concrete", 1f, 2.35f, 0, 3f, 0.4f, 0.2f));
            lefts[i] = bone();
            rights[i] = bone();
            for (Bone half : new Bone[]{lefts[i], rights[i]}) {
                half.add(Sys.box("white_concrete", 0, 1.2f, 0, 1, 2.2f, 0.34f));
                half.add(Sys.box("blue_concrete", 0, 2.4f, 0, 1, 0.3f, 0.4f));
                half.add(Sys.box("light_gray_concrete", 0, 1.5f, -0.19f, 0.8f, 0.2f, 0.05f));
                half.add(Sys.box("light_gray_concrete", 0, 1.1f, -0.19f, 0.6f, 0.2f, 0.05f));
            }
        }
        for (int i = 0; i < cookies.length; i++) {
            cookies[i] = bone();
            cookies[i].add(Sys.box("lime_concrete", 0, 0.6f, 0, 0.5f, 0.5f, 0.18f));
            cookies[i].add(Sys.box("lime_concrete", 0, 0.6f, 0, 0.5f, 0.5f, 0.18f).rotZ(0.78));
            cookies[i].add(Sys.box("white_concrete", 0, 0.6f, 0, 0.12f, 0.4f, 0.22f));
            cookies[i].add(Sys.box("white_concrete", 0, 0.6f, 0, 0.4f, 0.12f, 0.22f));
        }
        stripes = new Bone[6];
        for (int i = 0; i < stripes.length; i++) {
            stripes[i] = bone();
            for (int s = -1; s <= 1; s += 2) {
                stripes[i].add(Sys.box("light_gray_stained_glass", s * 1.6f, 0.04f, 0, 1.4f, 0.05f, 0.5f).rotY(s * 0.6));
            }
        }
        bin = bone();
        bin.add(Sys.box("black_concrete", 0, 0.1f, -6.8f, HX * 2 + 0.6f, 0.2f, 2f));
        for (int i = 0; i < 9; i++) {
            bin.add(Sys.box(i % 2 == 0 ? "red_concrete" : "crying_obsidian", -4 + i, 0.5f, -HZ - 0.6f, 0.4f,
                    i % 2 == 0 ? 1f : 0.6f, 0.4f));
        }
        Bone border = bone();
        Sys.border(border, Fence.box(0, 0, HX, HZ));
        boundary(border);
    }

    private float z(int i, int t) {
        return SPAWN - speed * (t - start - i * interval);
    }

    private boolean live(int i, int t) {
        return t >= start + i * interval && z(i, t) > -HZ;
    }

    @Override
    public int duration() {
        return start + (count - 1) * interval + Math.round((SPAWN + HZ) / speed) + 16;
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 4 ? Fence.box(0, 0, HX, HZ) : null;
    }

    private List<Hit> zones(int i, float z) {
        float w = HX + 0.6f;
        if (kind[i] == LOW) return List.of(new Hit.Lane(-w, z, w, z, 0.4f, 0, Sys.LOW));
        if (kind[i] == HIGH) return List.of(new Hit.Lane(-w, z, w, z, 0.4f, Sys.HEAD, Sys.ROOF));
        return List.of(new Hit.Lane(-w, z, door[i] - DOOR, z, 0.4f, 0, Sys.FULL),
                new Hit.Lane(door[i] + DOOR, z, w, z, 0.4f, 0, Sys.FULL));
    }

    @Override
    protected void frame(int t, Frame f) {
        boolean on = t >= stage.warn() && t < duration() - 12;
        if (on) f.push(0, 0, 14, 0, 0, -drag);
        if (t >= stage.warn() + 10 && t < duration() - 8) f.hit(new Hit.Rect(0, -6.8f, HX + 0.3f, 1f, 0, -1, Sys.ROOF));
        Sys.pose(f, bin).at(0, -1.4f * (1 - smooth(t / 12f)), 0);
        for (int i = 0; i < stripes.length; i++) {
            float way = (i * 2.4f + t * speed) % 14.4f;
            Sys.pose(f, stripes[i]).at(0, 0, 7 - way);
        }
        int shown = 0;
        for (Bone[] set : new Bone[][]{lows, highs, lefts, rights}) for (Bone bone : set) f.bone(bone).hide();
        for (Bone bone : cookies) f.bone(bone).hide();
        for (int i = 0; i < count; i++) {
            if (live(i, t)) {
                float z = z(i, t);
                int slot = i % 5;
                if (t >= stage.warn()) for (Hit hit : zones(i, z)) f.hit(hit);
                if (kind[i] == LOW) Sys.pose(f, lows[slot]).at(0, 0, z);
                else if (kind[i] == HIGH) Sys.pose(f, highs[slot]).at(0, 0, z);
                else {
                    float a = door[i] - DOOR - 0.15f + HX, b = HX - door[i] - DOOR - 0.15f;
                    if (a > 0.1f) Sys.pose(f, lefts[slot]).at(-HX + a / 2, 0, z).scale(a, 1, 1);
                    if (b > 0.1f) Sys.pose(f, rights[slot]).at(HX - b / 2, 0, z).scale(b, 1, 1);
                }
                if (t == start + i * interval) f.sound("ui.button.click", 0, 2, z, 3f, 0.7f);
            }
            if (cookie[i] == null || eaten[i]) continue;
            float cz = z(i, t - interval / 2);
            if (cz > SPAWN || cz < -HZ || shown >= cookies.length) continue;
            Sys.pose(f, cookies[shown++]).at(cookie[i][0], 0, cz).rotY(t * 0.15);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(cookie[i][0], cz) < 0.9f && actor.air < 1.2f) {
                    eaten[i] = true;
                    f.affect("infection", -1, cookie[i][0], cz, 1f);
                    Sys.ding(f, cookie[i][0], 1, cz);
                    break;
                }
            }
        }
        if (t == 3) f.notice("KEEP SCROLLING: the bottom is deleted", Sys.BAD);
        if (on && t % 10 == 0) {
            f.particle("SMOKE", 0, 0.3f, -6.8f, 14, 2.2f);
            f.sound("block.note_block.hat", 0, 1, -6, 1.5f, 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < start) return Coach.NONE;
        float x = me.pos.x;
        boolean gate = false;
        boolean jump = false, sneak = false;
        for (int i = 0; i < count; i++) {
            if (t < start + i * interval) break;
            float z = z(i, t);
            float ahead = z - me.pos.z;
            if (kind[i] == GATE && !gate && ahead > -0.7f) {
                gate = true;
                x = door[i];
            }
            if (kind[i] == LOW) jump |= ahead > -0.2f && ahead <= 0.6f + speed * 1.5f;
            if (kind[i] == HIGH) sneak |= ahead > -0.7f && ahead <= speed * 3 + 0.7f;
        }
        // One steady spot near the middle, leaning into the drag
        Coach go = Coach.run(x, 0.3f + drag, "Keep your place");
        if (jump && me.air <= 0.001f) return go.andJump();
        return sneak && me.air <= 0.001f ? go.andSneak() : go;
    }
}
