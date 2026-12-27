package com.blockforge.chaoscraft.api.rig;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** A little shrine that comes for whoever carries the mode's status. Stand inside to shake one stack off. */
public final class CleanseShrine extends DodgeScript {
    public static final String ID = "cleanse_shrine";
    private static final float RADIUS = 1.8f;
    static final int HOLD = 30;

    /**
     * What one mode's shrine is made of.
     *
     * @param heart    the block of the thing floating in the middle
     * @param colour   of the dust above it
     * @param particle thrown up when it is used
     */
    public record Look(String name, String floor, String pillar, String lamp, String heart, int colour,
                       String particle, String sound) {}

    private final Look look;
    private final Map<UUID, Integer> held = new HashMap<>();
    private Bone base, heart, halo;
    private int usedAt = -1;

    private CleanseShrine(Look look) {
        this.look = look;
    }

    public static DodgeSpec spec(Look look, String howTo) {
        return DodgeSpec.of(ID, look.name(), DodgeSpec.Kind.ARENA, 1, Set.of(DodgeSpec.Move.HOLD), true, howTo,
                10, 0, 0, () -> new CleanseShrine(look),
                DodgeSpec.option("active-ticks", 240, 100, 600, "How long it stays"));
    }

    @Override
    protected void build() {
        base = bone().addAll(Shapes.disc(look.floor(), RADIUS, 0.14f, 0.07f, 5));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = cos(a) * RADIUS;
            float z = sin(a) * RADIUS;
            base.add(Part.box(look.pillar(), x, 0.9f, z, 0.35f, 1.8f, 0.35f));
            base.add(Part.box(look.lamp(), x, 2.0f, z, 0.55f, 0.55f, 0.55f));
        }
        base.parts.forEach(Part::ghost);
        heart = bone();
        heart.add(Part.box(look.heart(), 0, 0, 0, 0.45f, 0.45f, 0.45f).glow(look.colour()));
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8;
            heart.add(Part.box(look.heart(), cos(a) * 0.6f, 0, sin(a) * 0.6f, 0.16f, 0.16f, 0.16f));
        }
        heart.parts.forEach(Part::ghost);
        halo = bone().addAll(Shapes.ring(look.lamp(), RADIUS, 24, 0.12f, 0.08f, 0.14f));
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
        f.bone(heart).at(0, 1.7f + 0.2f * sin(t * 0.12) + (usedAt < 0 ? 0 : (t - usedAt) * 0.25f), 0)
                .rotY(t * 0.09).scale(usedAt < 0 ? appear : scale);
        f.bone(halo).at(0, 0, 0).rotY(t * 0.03).scale(scale);

        if (t == 0) f.sound(look.sound(), 0, 1, 0, 3f, 0.8f);
        if (usedAt >= 0) return;
        for (Actor actor : stage.actors) {
            boolean inside = actor.distanceXZ(0, 0) <= RADIUS && actor.pos.y < 2;
            int ticks = inside ? held.merge(actor.id, 1, Integer::sum) : 0;
            if (!inside) held.remove(actor.id);
            if (inside && ticks % 6 == 0) {
                f.sound("block.note_block.chime", 0, 1, 0, 2f, 0.6f + ticks / (float) HOLD);
                f.dust(look.colour(), actor.pos.x, 1f, actor.pos.z, 8, 0.4f, 1.2f);
            }
            if (ticks >= HOLD) {
                usedAt = t;
                stage.release(actor);
                f.sound(look.sound(), 0, 1, 0, 3f, 1.4f);
                f.particle(look.particle(), 0, 1.5f, 0, 40, 0.8f);
                break;
            }
        }
        if (t % 6 == 0) f.dust(look.colour(), 0, 2.6f, 0, 4, 0.5f, 1.2f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return Coach.go(0, 0, "Stand in the shrine");
    }
}
