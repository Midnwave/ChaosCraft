package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Return every book to the librarian's list. Whenever the librarian stops to listen, move no faster
 * than a sneak. A golden book sits right under their nose.
 */
class QuietLibrary extends LessonJob {
    private static final float DESK = 11f;

    private final Tasks.Pickups books = new Tasks.Pickups();
    private Bone[] volumes;
    private Bone desk, librarian, ears, golden, shelves;
    private int count, quiet, listen;
    private boolean goldTaken;

    @Override
    protected void make() {
        count = Math.round(stage.option("books"));
        quiet = beat(stage.option("quiet-gap"), 50);
        listen = beat(stage.option("listen-ticks"), 20);
        double base = stage.random.nextDouble() * Math.PI * 2;
        volumes = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] at = polar(base + Math.PI * 2 * i / count, 6 + stage.random.nextInt(3));
            books.add(at[0], at[1]);
            volumes[i] = bone();
            String cover = School.MATS[i % School.MATS.length];
            volumes[i].add(School.box(cover, 0, 0, 0, 0.75f, 0.12f, 0.95f));
            volumes[i].add(School.box("white_concrete", 0.04f, 0.14f, 0, 0.66f, 0.18f, 0.86f));
            volumes[i].add(School.box(cover, 0, 0.29f, 0, 0.75f, 0.12f, 0.95f));
        }
        desk = bone();
        desk.add(School.box("dark_oak_planks", 0, 0.7f, -1.0f, 3.2f, 1.4f, 0.6f));
        desk.add(School.box("bookshelf", -1.1f, 1.65f, -1.0f, 0.7f, 0.5f, 0.5f));
        desk.add(School.box("lantern", 1.1f, 1.65f, -1.0f, 0.5f, 0.5f, 0.5f));
        librarian = School.teacher(bone(), 1.1f, "brown_wool");
        ears = bone();
        for (int k = -1; k <= 1; k += 2) {
            ears.add(School.box("pink_concrete", k * 0.62f, 2.55f, 0, 0.2f, 0.55f, 0.35f).glow(0xFF4040));
        }
        golden = bone();
        golden.add(School.box("gold_block", 0, 0.1f, 0, 0.7f, 0.2f, 0.9f));
        golden.add(School.box("yellow_concrete", 0, 0.24f, 0, 0.6f, 0.08f, 0.8f));
        shelves = bone();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * (0.45 + i * 0.12);
            if (Math.abs(a - Math.PI) < 0.01) continue;
            float[] at = polar(a, 12.6f);
            shelves.add(School.box("bookshelf", at[0], 1.6f, at[1], 2.6f, 3.2f, 0.8f).rotY(a));
            shelves.add(School.box("dark_oak_planks", at[0], 3.35f, at[1], 2.8f, 0.3f, 1.0f).rotY(a));
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return count * 55 + 180;
    }

    @Override
    protected String task() {
        return "Gather the books. Sneak when the librarian listens";
    }

    /** Ticks into the current round of quiet and listening; negative before the first. */
    private int into(int t) {
        int from = stage.warn() + 10;
        return t < from ? -1 : (t - from) % (quiet + listen);
    }

    private boolean listening(int t) {
        return into(t) >= quiet;
    }

    /** True when a listen is on or a moment off. */
    private boolean hush(int t) {
        return listening(t) || listening(t + 4);
    }

    @Override
    protected void work(int t, Frame f) {
        if (listening(t)) {
            for (Actor actor : stage.actors) {
                if (Math.hypot(actor.velocity.x, actor.velocity.z) > 0.1 || actor.air > 0.35f) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.3f, 0, 3));
                    if (t % 5 == 0) {
                        f.notice("SHHH!", BAD);
                        f.sound("block.fire.extinguish", actor.pos.x, 1.5f, actor.pos.z, 3f, 1.8f);
                        f.particle("ANGRY_VILLAGER", actor.pos.x, 2.4f, actor.pos.z, 4, 0.4f);
                    }
                }
            }
        }
        int taken = books.take(stage.actors);
        if (taken >= 0) f.sound("item.book.page_turn", books.x(taken), 1, books.z(taken), 3f, 1f);
        for (Actor actor : stage.actors) {
            if (!goldTaken && actor.distanceXZ(0, DESK - 2.6f) <= 1.1f) {
                goldTaken = true;
                star(f, actor);
            }
        }
    }

    @Override
    protected boolean done() {
        return books.all();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(shelves).at(0, -down, 0);
        f.bone(desk).at(0, -down, DESK);
        boolean on = listening(t) && running(t);
        boolean soon = !on && running(t) && into(t) >= quiet - 20 && into(t) < quiet;
        float yaw = on ? (float) Math.atan2(stage.target.pos.x, stage.target.pos.z - DESK) : (float) Math.PI;
        float lean = on ? 0.25f : 0;
        f.bone(librarian).at(0, -down + (soon ? sin(t * 0.9) * 0.06f : 0), DESK).rotY(yaw).rotZ(on ? sin(t * 0.1) * lean : 0);
        if (on || soon) f.bone(ears).at(0, -down, DESK).rotY(yaw).scale(1, 1, 1);
        else hide(f, ears);
        for (int i = 0; i < count; i++) {
            if (books.taken(i)) hide(f, volumes[i]);
            else f.bone(volumes[i]).at(books.x(i), 0.25f - down + sin(t * 0.1 + i) * 0.08f, books.z(i)).rotY(t * 0.03 + i);
        }
        if (goldTaken) hide(f, golden);
        else {
            f.bone(golden).at(0, 0.3f - down, DESK - 2.6f).rotY(t * 0.05);
            if (t % 6 == 0) f.particle("WAX_ON", 0, 0.8f, DESK - 2.6f, 3, 0.3f);
        }
        if (running(t) && into(t) == quiet - 20) {
            f.notice("The librarian looks up... hush", 0xFFD84A);
            f.sound("entity.villager.ambient", 0, 3, DESK, 3f, 1.3f);
        }
        if (on && t % 4 == 0) {
            for (Actor actor : stage.actors) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * 2 * i / 12;
                    f.dust(0x60A0FF, actor.pos.x + sin(a) * 0.7f, 0.15f, actor.pos.z + cos(a) * 0.7f, 1, 0, 1.1f);
                }
            }
        }
        if (passed(t)) {
            f.notice("All books home. Lovely and quiet", GOOD);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        Coach go = books.coach(me, "Gather the books");
        if (!hush(t)) return go;
        return new Coach(go.x(), go.z(), false, true, false, "Quietly...");
    }
}
