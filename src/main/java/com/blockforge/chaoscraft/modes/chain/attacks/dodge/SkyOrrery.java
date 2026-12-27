package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A great ringed sphere high over the arena. Its needle swings toward where the next big threat
 * will come from, and it spins faster as the round heats up. It never hurts: it warns.
 */
public class SkyOrrery extends DodgeScript {
    private static final float HEIGHT = 17;
    private static final String[] METALS = {"gold_block", "waxed_copper_block", "iron_block"};

    private final Bone[] rings = new Bone[3];
    private Bone core, needle;
    private float heading;
    private float spin;

    @Override
    protected void build() {
        float s = stage.size();
        for (int r = 0; r < 3; r++) {
            rings[r] = bone().addAll(Shapes.ring(METALS[r], (3.6f + r * 1.5f) * s, 26 + r * 6, 0.3f, 0.45f, 0));
            for (int i = 0; i < 4; i++) {
                double a = Math.PI / 2 * i;
                rings[r].add(Part.box("sea_lantern", cos(a) * (3.6f + r * 1.5f) * s, 0, sin(a) * (3.6f + r * 1.5f) * s,
                        0.55f, 0.55f, 0.55f));
            }
            rings[r].parts.forEach(Part::ghost);
        }
        core = bone().addAll(Shapes.orb("shroomlight", 1.3f * s));
        core.parts.forEach(Part::ghost);
        needle = bone();
        needle.add(Part.box("iron_block", 0, 0, 3.8f * s, 0.3f, 0.3f, 7.6f * s).ghost());
        needle.add(Part.box("redstone_block", 0, 0, 7.8f * s, 0.9f, 0.9f, 0.9f).rotZ(Math.PI / 4).glow(0xFF3333).ghost());
    }

    @Override
    public int duration() {
        return Math.round(stage.option("active-ticks"));
    }

    @Override
    protected void frame(int t, Frame f) {
        float appear = smooth(t / 30f) * (1 - smooth((t - (duration() - 20)) / 20f));
        spin += (0.012f + 0.05f * stage.intensity) * stage.speed();
        if (!Float.isNaN(stage.nextThreat)) heading += wrap(stage.nextThreat - heading) * 0.08f;
        else heading += 0.02f;

        f.bone(rings[0]).at(0, HEIGHT, 0).rotX(spin).rotZ(0.4).scale(appear);
        f.bone(rings[1]).at(0, HEIGHT, 0).rotZ(-spin * 0.8).rotX(1.1).scale(appear);
        f.bone(rings[2]).at(0, HEIGHT, 0).rotY(spin * 0.6).rotX(0.35).scale(appear);
        f.bone(core).at(0, HEIGHT, 0).rotY(spin * 2).scale(appear * (1 + 0.08f * sin(t * 0.3)));
        f.bone(needle).at(0, HEIGHT, 0).rotY(heading).rotX(0.55).scale(appear);

        if (t == 0) f.sound("block.beacon.activate", 0, HEIGHT, 0, 4f, 0.5f);
        int tickEvery = Math.max(8, Math.round(30 - 20 * stage.intensity));
        if (t % tickEvery == 0) f.sound("block.note_block.hat", 0, HEIGHT, 0, 3f, 0.6f + stage.intensity);
        if (t % 5 == 0) {
            f.dust(0xFFCC55, sin(heading) * 6.5f, HEIGHT - 4f, cos(heading) * 6.5f, 8, 0.3f, 2f);
        }
    }
}
