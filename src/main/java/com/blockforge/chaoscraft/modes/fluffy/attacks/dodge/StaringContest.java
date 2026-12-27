package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A kitten and a puppy the size of houses peer over the fence. Meet the puppy's eyes and you melt;
 * look away from the kitten and it takes offence. They creep to new places between glares, and at
 * the end both stare at once.
 */
public class StaringContest extends ZoneScript {
    private static final float YARD = 7.5f;
    private static final float FAR = 9.2f;
    private static final int OPEN = 30;
    private static final int GLARE = 24;

    private static final class Look {
        int from, who; // 1 puppy, 2 kitten, 3 both
        float cat, dog;
    }

    private record Roll(int from, float x, float z, float dx, float dz) {}

    private final List<Look> looks = new ArrayList<>();
    private final List<Roll> rolls = new ArrayList<>();
    private Bone cat, dog, catShut, dogShut, catGlow, dogGlow, fence;
    private Bone[] yarn;
    private int glares, gap, nextRoll, end;

    @Override
    protected void build() {
        glares = Math.round(stage.option("glares"));
        gap = Math.max(20, Math.round(30 / stage.speed()));
        nextRoll = stage.warn() + 10;
        float catAngle = (float) (stage.random.nextDouble() * Math.PI * 2);
        float dogAngle = catAngle + (float) Math.PI;
        int at = stage.warn() - 10;
        int last = 0;
        for (int i = 0; i < glares; i++) {
            Look look = new Look();
            look.from = at;
            look.who = i >= glares - 2 ? 3 : 1 + stage.random.nextInt(2);
            if (i < glares - 2 && i >= 2 && look.who == last) look.who = 3 - look.who;
            last = look.who;
            if (i > 0) {
                catAngle += (stage.random.nextBoolean() ? 1 : -1) * (1.2f + stage.random.nextFloat() * 1.2f);
                dogAngle = catAngle + (float) Math.PI + (stage.random.nextFloat() - 0.5f) * 1.6f;
            }
            look.cat = catAngle;
            look.dog = dogAngle;
            looks.add(look);
            at += OPEN + GLARE + gap;
        }
        end = at;
        cat = bone();
        FluffyShapes.catHead(cat, 0, 2.3f, "white_wool", "pink_wool", "lime_concrete");
        dog = bone();
        FluffyShapes.dogHead(dog, 0, 2.3f, "yellow_terracotta", "brown_wool");
        catShut = lids("white_wool", 0.36f, 0.14f, 2.3f);
        dogShut = lids("yellow_terracotta", 0.34f, 0.25f, 2.3f);
        catGlow = bone();
        dogGlow = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(catGlow, "redstone_block", side * 0.83f, 0.32f, 2.35f, 0.42f);
            FluffyShapes.add(catGlow, "black_concrete", side * 0.83f, 0.32f, 2.82f, 0.12f, 0.7f, 0.1f);
            FluffyShapes.ball(dogGlow, "black_concrete", side * 0.78f, 0.55f, 2.3f, 0.52f);
            FluffyShapes.ball(dogGlow, "white_concrete", side * 0.62f, 0.78f, 2.75f, 0.17f);
            FluffyShapes.add(dogGlow, "light_blue_concrete", side * 0.95f, 0.15f, 2.72f, 0.2f, 0.2f, 0.1f);
        }
        yarn = new Bone[4];
        String[] wool = {"red_wool", "purple_wool", "cyan_wool", "pink_wool"};
        for (int i = 0; i < yarn.length; i++) {
            yarn[i] = bone();
            FluffyShapes.yarnBall(yarn[i], 0, 0.8f * stage.size(), wool[i], "white_wool");
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    private Bone lids(String fur, float x, float y, float r) {
        Bone b = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(b, fur, side * x * r, y * r, r * 1.03f, 0.4f * r, 0.34f * r, 0.12f * r);
            FluffyShapes.add(b, "black_concrete", side * x * r, y * r, r * 1.1f, 0.36f * r, 0.05f * r, 0.04f * r);
        }
        return b;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return end + 10;
    }

    private int index(int t) {
        int found = 0;
        for (int i = 0; i < looks.size(); i++) if (t >= looks.get(i).from) found = i;
        return found;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Look look : looks) {
            int k = t - look.from - OPEN;
            if (k < 0 || k >= GLARE) continue;
            if (look.who != 2) hits.add(new Hit.Stare(sin(look.dog) * FAR, cos(look.dog) * FAR, 0, 0, 14));
            if (look.who != 1) hits.add(new Hit.Unseen(sin(look.cat) * FAR, cos(look.cat) * FAR, 0, 0, 14));
        }
        for (Roll roll : rolls) {
            int age = t - roll.from();
            if (age >= 12 && age <= 76) {
                hits.add(new Hit.Circle(roll.x() + roll.dx() * (age - 12), roll.z() + roll.dz() * (age - 12),
                        0.8f * stage.size(), 0, 1.6f));
            }
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        for (Look look : looks) {
            int k = t - look.from - OPEN;
            if (k < -8 || k >= GLARE) continue;
            if (look.who == 1) {
                float x = sin(look.dog) * FAR, z = cos(look.dog) * FAR;
                return coach.lookingAt(2 * me.pos.x - x, 2 * me.pos.z - z).saying("Look away!");
            }
            return coach.lookingAt(sin(look.cat) * FAR, cos(look.cat) * FAR).saying("Look at the kitten!");
        }
        return coach;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t >= nextRoll && t < end - 70) {
            Actor prey = stage.actors.get(rolls.size() % stage.actors.size());
            double a = stage.random.nextDouble() * Math.PI * 2;
            float sx = sin(a) * (YARD - 0.5f), sz = cos(a) * (YARD - 0.5f);
            float dx = prey.pos.x - sx, dz = prey.pos.z - sz, length = (float) Math.hypot(dx, dz);
            if (length < 2) {
                sx = -sx;
                sz = -sz;
                dx = prey.pos.x - sx;
                dz = prey.pos.z - sz;
                length = Math.max(1, (float) Math.hypot(dx, dz));
            }
            float speed = Math.min(0.32f, 0.22f * stage.speed());
            rolls.add(new Roll(t, sx, sz, dx / length * speed, dz / length * speed));
            nextRoll = t + Math.max(24, Math.round(32 / stage.speed()));
            replan();
        }

        int i = index(t);
        Look look = looks.get(i);
        Look before = looks.get(Math.max(0, i - 1));
        float move = smooth((t - look.from) / 16f);
        float catAngle = before.cat + (look.cat - before.cat) * move;
        float dogAngle = before.dog + (look.dog - before.dog) * move;
        int k = t - look.from;
        boolean opening = k >= 0 && k < OPEN, glaring = k >= OPEN && k < OPEN + GLARE;
        float rise = smooth(t / 20f);
        head(f, cat, catShut, catGlow, catAngle, look.who != 1, opening, glaring, k, rise, t);
        head(f, dog, dogShut, dogGlow, dogAngle, look.who != 2, opening, glaring, k, rise, t);

        float cx = sin(look.cat) * FAR, cz = cos(look.cat) * FAR, px = sin(look.dog) * FAR, pz = cos(look.dog) * FAR;
        if (k == 6) {
            if (look.who == 1) {
                f.notice("PUPPY EYES: look away!", 0x66CCFF);
                f.sound("entity.wolf.whine", px, 3, pz, 3f, 0.7f);
            } else if (look.who == 2) {
                f.notice("KITTEN GLARE: look at it!", 0xFF5555);
                f.sound("entity.cat.purreow", cx, 3, cz, 3f, 0.6f);
            } else {
                f.notice("BOTH: face the kitten, not the puppy!", 0xFFDD33);
                f.sound("entity.cat.purreow", cx, 3, cz, 3f, 0.6f);
                f.sound("entity.wolf.whine", px, 3, pz, 3f, 0.7f);
            }
        }
        if (opening && k > 10 && k % 6 == 0) f.sound("block.note_block.hat", 0, 2, 0, 2f, 1f + k / 40f);
        if (k == OPEN) {
            if (look.who != 2) f.sound("block.amethyst_block.chime", px, 4, pz, 3f, 1.8f);
            if (look.who != 1) f.sound("entity.cat.hiss", cx, 4, cz, 3f, 0.8f);
        }
        if (glaring && k % 3 == 0) {
            if (look.who != 1) beam(f, 0xFF2222, cx, cz);
            if (look.who != 2) beam(f, 0x66CCFF, px, pz);
        }

        int used = 0;
        for (int n = rolls.size() - 1; n >= 0 && used < yarn.length; n--) {
            Roll roll = rolls.get(n);
            int age = t - roll.from();
            if (age > 80) continue;
            float gone = Math.max(0, age - 12);
            f.bone(yarn[used++]).at(roll.x() + roll.dx() * gone + (age < 12 ? sin(age * 1.4) * 0.15f : 0),
                    0.8f * stage.size(), roll.z() + roll.dz() * gone)
                    .rotY((float) Math.atan2(roll.dx(), roll.dz())).rotX(gone * 0.3);
            if (age == 0) f.sound("block.wool.place", roll.x(), 1, roll.z(), 3f, 0.6f);
        }
        for (int n = used; n < yarn.length; n++) f.bone(yarn[n]).hide();
        if (t == end - 4) f.sound("entity.player.levelup", 0, 2, 0, 1.2f, 1.5f);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    private static void beam(Frame f, int colour, float x, float z) {
        for (int i = 1; i <= 8; i++) {
            float k = i / 10f;
            f.dust(colour, x * (1 - k), 4.2f - k * 2.6f, z * (1 - k), 1, 0.1f, 1.8f);
        }
    }

    private void head(Frame f, Bone face, Bone shut, Bone glow, float angle, boolean mine, boolean opening,
                      boolean glaring, int k, float rise, int t) {
        float x = sin(angle) * FAR, z = cos(angle) * FAR;
        float y = 3.8f - 7 * (1 - rise) + sin(t * 0.06 + angle) * 0.15f;
        boolean on = mine && glaring;
        float grow = on ? 1.15f : mine && opening ? 1 + 0.15f * k / OPEN : 1;
        float yaw = angle + (float) Math.PI;
        f.bone(face).at(x, y, z).rotY(yaw).rotX(0.2f).scale(grow);
        Frame.State lid = f.bone(shut).at(x, y, z).rotY(yaw).rotX(0.2f).scale(grow);
        if (on) lid.hide();
        else if (mine && opening) lid.scale(grow, grow * Math.max(0.15f, 1 - k / (float) OPEN), grow);
        Frame.State eyes = f.bone(glow).at(x, y, z).rotY(yaw).rotX(0.2f).scale(grow);
        if (on) eyes.danger();
        else eyes.hide();
    }
}
