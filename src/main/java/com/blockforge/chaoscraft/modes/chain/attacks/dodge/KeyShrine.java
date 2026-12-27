package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** A floating golden key in a little shrine. Stand inside it to unlock one of your shackles. */
public class KeyShrine extends DodgeScript {
    private static final float RADIUS = 1.8f;
    private static final int HOLD = 30;

    private Bone base, key, halo;
    private final Map<UUID, Integer> held = new HashMap<>();
    private int usedAt = -1;

    @Override
    protected void build() {
        base = bone().addAll(Shapes.disc("polished_blackstone", RADIUS, 0.14f, 0.07f, 5));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = cos(a) * RADIUS;
            float z = sin(a) * RADIUS;
            base.add(Part.box("polished_blackstone_bricks", x, 0.9f, z, 0.35f, 1.8f, 0.35f));
            base.add(Part.box("soul_lantern", x, 2.0f, z, 0.55f, 0.55f, 0.55f));
            base.addAll(Shapes.chain(new Vector3f(x, 1.8f, z), new Vector3f(x * 0.4f, 3.4f, z * 0.4f), 0.14f));
        }
        base.parts.forEach(Part::ghost);
        key = bone();
        key.add(Part.box("gold_block", 0, 0, 0, 0.18f, 0.9f, 0.18f));
        key.add(Part.box("gold_block", 0.22f, -0.3f, 0, 0.3f, 0.14f, 0.16f));
        key.add(Part.box("gold_block", 0.18f, -0.08f, 0, 0.22f, 0.14f, 0.16f));
        for (int i = 0; i < 10; i++) {
            double a = 2 * Math.PI * i / 10;
            key.add(Part.box("gold_block", cos(a) * 0.3f, 0.7f + sin(a) * 0.3f, 0, 0.16f, 0.22f, 0.16f)
                    .rotZ(a).glow(0xFFD700));
        }
        key.parts.forEach(Part::ghost);
        halo = bone().addAll(Shapes.ring("lime_stained_glass", RADIUS, 24, 0.25f, 0.08f, 0.2f));
        halo.parts.forEach(Part::ghost);
    }

    @Override
    public int duration() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    protected void frame(int t, Frame f) {
        float appear = smooth(t / 20f);
        float leave = usedAt < 0 ? smooth((t - (duration() - 20)) / 20f) : smooth((t - usedAt) / 14f);
        float scale = Math.max(0, appear - leave);
        f.bone(base).scale(scale);
        f.bone(key).at(0, 1.7f + 0.2f * sin(t * 0.12) + (usedAt < 0 ? 0 : (t - usedAt) * 0.25f), 0)
                .rotY(t * 0.09).scale(usedAt < 0 ? appear : scale);
        f.bone(halo).at(0, 0, 0).rotY(t * 0.03).scale(scale);

        if (usedAt >= 0) return;
        for (Actor actor : stage.actors) {
            boolean inside = actor.distanceXZ(0, 0) <= RADIUS && actor.pos.y < 2;
            int ticks = inside ? held.merge(actor.id, 1, Integer::sum) : 0;
            if (!inside) held.remove(actor.id);
            if (inside && ticks % 6 == 0) {
                f.sound("block.note_block.chime", 0, 1, 0, 2f, 0.6f + ticks / (float) HOLD);
                f.dust(0x55FF55, actor.pos.x, 1f, actor.pos.z, 8, 0.4f, 1.2f);
            }
            if (ticks >= HOLD) {
                usedAt = t;
                stage.release(actor);
                f.sound("block.chain.break", 0, 1, 0, 3f, 1.4f);
                f.sound("block.amethyst_block.chime", 0, 1, 0, 3f, 1f);
                f.particle("TOTEM_OF_UNDYING", 0, 1.5f, 0, 40, 0.6f);
                break;
            }
        }
        if (t == 0) f.sound("block.amethyst_block.resonate", 0, 1, 0, 3f, 1f);
        if (t % 6 == 0) f.dust(0xFFD700, 0, 2.6f, 0, 4, 0.5f, 1.2f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return Coach.go(0, 0, "Stand in the shrine to lose a shackle");
    }
}
