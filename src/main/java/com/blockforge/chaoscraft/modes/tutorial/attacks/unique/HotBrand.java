package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The lesson on Doom's brands: carry each glowing practice brand to the quenching basin. It heats in
 * your hands, so cool it on the wet stone halfway, and hop the steam the basin lets off.
 */
class HotBrand extends LessonJob {
    private float[] anvil, basin, stone;
    private Bone anvilBone, basinBone, stoneBone, brand;
    private Waves steam;
    private UUID holder;
    private float bx, bz;
    private int brands, quenched, heat, limit, gap, rested;
    private boolean cooled, burnt;

    @Override
    protected void make() {
        brands = Math.round(stage.option("brands"));
        limit = beat(stage.option("burn-ticks"), 48);
        gap = beat(stage.option("steam-gap"), 40);
        double a = stage.random.nextDouble() * Math.PI * 2;
        double turn = stage.random.nextBoolean() ? 2.6 : -2.6;
        anvil = polar(a, 8);
        basin = polar(a + turn, 8);
        stone = new float[]{(anvil[0] + basin[0]) / 2, (anvil[1] + basin[1]) / 2};
        bx = anvil[0];
        bz = anvil[1];
        steam = new Waves(0.3f * stage.speed(), 18, 0xD0E8FF);

        anvilBone = bone();
        anvilBone.add(School.box("polished_blackstone", 0, 0.25f, 0, 1.4f, 0.5f, 1.4f));
        anvilBone.add(School.box("anvil[facing=east]", 0, 0.85f, 0, 1.0f, 0.7f, 1.0f));
        basinBone = bone();
        for (Part part : Shapes.ring("deepslate_tiles", 1.45f, 20, 0.4f, 0.8f, 0.4f)) basinBone.add(part.ghost());
        for (Part part : Shapes.disc("blue_stained_glass", 1.3f, 0.3f, 0.45f, 3)) basinBone.add(part.ghost());
        for (int k = -1; k <= 1; k += 2) {
            basinBone.add(School.box("polished_deepslate", k * 1.65f, 1.0f, 0, 0.35f, 2.0f, 0.35f));
            basinBone.add(School.box("soul_lantern", k * 1.65f, 2.3f, 0, 0.6f, 0.6f, 0.6f));
        }
        stoneBone = bone();
        for (Part part : Shapes.disc("prismarine_bricks", 1.3f, 0.1f, 0.05f, 4)) stoneBone.add(part.ghost());
        for (Part part : Shapes.disc("blue_stained_glass", 0.95f, 0.08f, 0.14f, 3)) stoneBone.add(part.ghost());
        brand = bone();
        brand.add(School.box("iron_block", 0, 0, -0.45f, 0.14f, 0.14f, 1.1f));
        brand.add(School.box("stripped_oak_log[axis=z]", 0, 0, -1.15f, 0.26f, 0.26f, 0.45f));
        brand.add(School.box("shroomlight", 0, 0, 0.3f, 0.6f, 0.6f, 0.2f).glow(0xFF8020));
        brand.add(School.box("magma_block", 0, 0, 0.24f, 0.75f, 0.14f, 0.14f));
        brand.add(School.box("magma_block", 0, 0, 0.24f, 0.14f, 0.75f, 0.14f));
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return brands * 210 + 110;
    }

    @Override
    protected String task() {
        return "Lesson: brands. Quench them in the basin";
    }

    private Actor carrier() {
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) return actor;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() + 30 && (t - stage.warn() - 30) % gap == 0) steam.add(basin[0], basin[1], t + 24);
        Actor actor = carrier();
        if (actor == null) {
            holder = null;
            if (t < rested) return;
            for (Actor near : stage.actors) {
                if (near.distanceXZ(bx, bz) <= 1.3f && near.air < 1.3f) {
                    holder = near.id;
                    cooled = false;
                    f.sound("item.firecharge.use", bx, 1, bz, 2f, 1.3f);
                    break;
                }
            }
            return;
        }
        bx = actor.pos.x;
        bz = actor.pos.z;
        if (actor.distanceXZ(stone[0], stone[1]) <= 1.4f) {
            if (heat > 0 && t % 4 == 0) f.sound("block.fire.extinguish", stone[0], 0.3f, stone[1], 1f, 1.6f);
            heat = Math.max(0, heat - 5);
            if (heat <= 4) cooled = true;
        } else {
            heat++;
        }
        if (heat >= limit) {
            f.hit(new Hit.Circle(bx, bz, 0.4f, 0, 3));
            f.notice("Too hot! You dropped it", BAD);
            f.particle("LAVA", bx, 1, bz, 14, 0.4f);
            burnt = true;
            holder = null;
            heat = 0;
            rested = t + 24;
        } else if (actor.distanceXZ(basin[0], basin[1]) <= 1.9f) {
            quenched++;
            holder = null;
            heat = 0;
            rested = t + 12;
            bx = anvil[0];
            bz = anvil[1];
            f.sound("block.fire.extinguish", basin[0], 1, basin[1], 3f, 0.8f);
            f.particle("LARGE_SMOKE", basin[0], 1, basin[1], 30, 0.6f);
            if (quenched < brands) f.notice("Quenched! Fetch the next brand", GOOD);
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(steam.hits(t));
    }

    @Override
    protected boolean done() {
        return quenched >= brands;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(anvilBone).at(anvil[0], -down, anvil[1]);
        f.bone(basinBone).at(basin[0], -down, basin[1]).rotY(Math.atan2(basin[0], basin[1]));
        f.bone(stoneBone).at(stone[0], -down * 0.2f, stone[1]);
        steam.show(t, f);
        Actor actor = carrier();
        if (succeeded() || quenched >= brands) {
            hide(f, brand);
        } else if (actor != null) {
            float yaw = (float) Math.atan2(actor.facing.x, actor.facing.z);
            f.bone(brand).at(actor.pos.x + cos(yaw) * 0.7f, 1.3f + actor.air, actor.pos.z - sin(yaw) * 0.7f).rotY(yaw);
            float full = heat / (float) limit;
            if (t % 3 == 0) {
                int dots = Math.round(full * 14);
                for (int i = 0; i < dots; i++) {
                    double a = Math.PI * 2 * i / 14;
                    f.dust(full > 0.65f ? 0xFF2010 : 0xFFB020, actor.pos.x + sin(a) * 0.8f, 2.4f, actor.pos.z + cos(a) * 0.8f,
                            1, 0, 1.2f);
                }
            }
            if (full > 0.65f && t % 6 == 0) f.sound("block.note_block.bit", actor.pos.x, 1, actor.pos.z, 1.5f, 1.8f);
        } else {
            f.bone(brand).at(bx, 1.5f - down, bz).rotX(Math.PI / 2 - 0.3);
            if (t % 5 == 0) f.particle("FLAME", bx, 1.6f, bz, 3, 0.2f);
        }
        if (t % 6 == 0) f.particle("SPLASH", stone[0], 0.4f, stone[1], 6, 0.6f);
        if (passed(t)) {
            f.notice(burnt ? "All quenched!" : "All quenched without a single burn!", GOOD);
            starAll(f);
        }
        if (succeeded() && !burnt && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (steam.near(t, me, 5)) return rest("Hop the steam");
        if (holder == null) return Coach.run(bx, bz, "Pick up the brand");
        if (!holder.equals(me.id)) return rest("Hop the steam");
        if (!cooled) {
            return me.distanceXZ(stone[0], stone[1]) < 0.5f ? rest("Let it cool")
                    : Coach.run(stone[0], stone[1], "Cool it on the wet stone");
        }
        return Coach.run(basin[0], basin[1], "Into the basin!");
    }
}
