package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A huge iron doughnut hangs over you and drops, ringed by a chain so you cannot run out from under it.
 * The only roof you want is its hole. Each drop gives less warning than the last.
 */
public class TorusPress extends DodgeScript {
    private static final int AROUND = 22;
    private static final int TUBE = 6;
    private static final int FALL = 8;
    private static final int REST = 14;
    private static final float HANG = 13;

    private Bone torus, footprint, hole, chains;
    private float major, minor;
    private final Vector3f centre = new Vector3f();

    @Override
    protected void build() {
        major = 4.0f * stage.size();
        minor = 1.7f * stage.size();
        torus = bone();
        String[] blocks = {"iron_block", "iron_block", "polished_deepslate", "netherite_block", "polished_deepslate", "iron_block"};
        for (int k = 0; k < TUBE; k++) {
            double psi = 2 * Math.PI * k / TUBE;
            float ring = major + minor * cos(psi);
            float y = minor + minor * sin(psi);
            float length = (float) (2 * Math.PI * ring / AROUND) * 1.06f;
            float depth = (float) (2 * Math.PI * minor / TUBE) * 1.12f;
            for (int i = 0; i < AROUND; i++) {
                double a = 2 * Math.PI * i / AROUND;
                torus.add(Part.box(i % 2 == 0 ? blocks[k] : "gray_concrete", cos(a) * ring, y, sin(a) * ring,
                        0.3f, depth, length).rotZ(psi).rotY(-a).ghost());
            }
        }
        footprint = bone().addAll(Shapes.ring("orange_stained_glass", major + minor, 36, 0.25f, 0.08f, 0.06f));
        footprint.addAll(Shapes.ring("orange_stained_glass", major - minor, 28, 0.25f, 0.08f, 0.06f));
        footprint.parts.forEach(Part::ghost);
        hole = bone().addAll(Shapes.disc("lime_stained_glass", (major - minor) * 0.6f, 0.06f, 0.05f, 4));
        hole.parts.forEach(Part::ghost);
        chains = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            chains.addAll(Shapes.chain(new Vector3f(cos(a) * major, 0, sin(a) * major),
                    new Vector3f(cos(a) * major * 0.4f, 9, sin(a) * major * 0.4f), 0.22f));
        }
        chains.parts.forEach(Part::ghost);
        rail(Fence.circle(0, 0, yard()));
    }

    private float yard() {
        return major + minor - 0.6f;
    }

    @Override
    public Fence fence(int t) {
        return t < startOf(presses()) ? Fence.circle(centre.x, centre.z, yard()) : null;
    }

    private int presses() {
        return Math.round(stage.option("presses"));
    }

    private int warnFor(int press) {
        return Math.max(14, Math.round(stage.warn() * (press == 0 ? 1 : press == 1 ? 0.75f : 0.65f)));
    }

    private int startOf(int press) {
        int at = 0;
        for (int i = 0; i < press; i++) at += warnFor(i) + FALL + REST;
        return at;
    }

    @Override
    public int duration() {
        return startOf(presses()) + 8;
    }

    /** Places the next drop so that standing still is under the iron, a few steps from the hole. */
    private void aim(Actor at, boolean first) {
        double a = first ? 0 : stage.random.nextDouble() * Math.PI * 2;
        float away = major + 0.6f;
        centre.set(at.pos.x + (float) Math.sin(a) * away, 0, at.pos.z + (float) Math.cos(a) * away);
    }

    @Override
    protected void frame(int t, Frame f) {
        int press = 0;
        while (press + 1 < presses() && t >= startOf(press + 1)) press++;
        int tick = t - startOf(press);
        int warn = warnFor(press);
        if (tick == 0) {
            aim(stage.target, press == 0);
            f.sound("block.chain.place", centre.x, 6, centre.z, 3f, 0.5f);
        }
        float fall = clamp01((tick - warn) / (float) FALL);
        float y = HANG * (1 - fall * fall);
        boolean gone = t >= startOf(presses());

        Frame.State body = f.bone(torus).at(centre.x, y, centre.z).rotY(t * 0.01);
        Frame.State marks = f.bone(footprint).at(centre.x, 0, centre.z);
        Frame.State safe = f.bone(hole).at(centre.x, 0, centre.z);
        Frame.State links = f.bone(chains).at(centre.x, y + minor * 2, centre.z);
        if (tick > warn) links.hide();
        if (gone) {
            body.hide();
            marks.hide();
            safe.hide();
        }

        boolean landing = !gone && tick >= warn + FALL - 2 && tick <= warn + FALL;
        f.hit(landing ? new Hit.Ring(centre.x, centre.z, major, minor * 2, 0, 2.5f)
                : new Hit.Ring(0, -1000, 0, 0, 0, 0));

        if (tick == warn) f.sound("entity.armor_stand.fall", centre.x, 6, centre.z, 3f, 0.5f);
        if (tick == warn + FALL) {
            f.sound("item.mace.smash_ground_heavy", centre.x, 0, centre.z, 3f, 0.6f);
            f.sound("block.anvil.land", centre.x, 0, centre.z, 3f, 0.5f);
            for (int i = 0; i < 12; i++) {
                double a = 2 * Math.PI * i / 12;
                f.particle("CAMPFIRE_COSY_SMOKE", centre.x + cos(a) * (major + minor), 0.2f,
                        centre.z + sin(a) * (major + minor), 3, 0.5f);
            }
        }
        if (tick < warn && tick % 5 == 0) f.dust(0x55FF55, centre.x, 0.3f, centre.z, 8, 0.8f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float dx = me.pos.x - centre.x;
        float dz = me.pos.z - centre.z;
        float distance = (float) Math.sqrt(dx * dx + dz * dz);
        float inside = Math.max(0, major - minor - 1f);
        if (distance <= inside) return new Coach(null, null, false, false, false, "Stay in the hole");
        return Coach.run(centre.x + dx / distance * inside, centre.z + dz / distance * inside, "Get into the hole");
    }
}
