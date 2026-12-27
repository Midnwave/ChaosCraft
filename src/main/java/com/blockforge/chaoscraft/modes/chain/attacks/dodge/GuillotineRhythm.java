package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A run of blades down a chained-off track: low orange ones to jump, high purple ones to sneak under.
 * The beat is uneven, and some blades change height on the way, so watch them and do not count.
 */
public class GuillotineRhythm extends DodgeScript {
    private static final float FROM = 18;
    private static final float TO = -14;
    private static final float WIDTH = 8;
    /** Where a blade that is going to change height does so. */
    private static final float FLIP = 9;

    private Bone[] blades, orange, purple;
    private boolean[] high, turncoat;
    private int[] at;
    private Bone rails;

    @Override
    protected void build() {
        int count = Math.round(stage.option("blades"));
        blades = new Bone[count];
        orange = new Bone[count];
        purple = new Bone[count];
        high = new boolean[count];
        turncoat = new boolean[count];
        at = new int[count];
        int when = stage.warn();
        for (int i = 0; i < count; i++) {
            high[i] = i == 1 || (i > 1 && stage.random.nextBoolean());
            turncoat[i] = i > 1 && stage.random.nextFloat() < 0.35f;
            at[i] = when;
            when += Math.max(14, Math.round((14 + stage.random.nextInt(8)) / stage.speed()));

            Bone blade = bone();
            blade.add(Part.box("iron_block", 0, 0, 0, WIDTH, 0.5f, 0.22f));
            for (int tooth = 0; tooth < 7; tooth++) {
                blade.add(Part.box("light_gray_concrete", -3f + tooth, 0, -0.22f, 0.3f, 0.3f, 0.3f)
                        .rotY(Math.PI / 4).ghost());
            }
            for (float side : new float[]{-WIDTH / 2 - 0.2f, WIDTH / 2 + 0.2f}) {
                blade.add(Part.box("polished_blackstone", side, 0, 0, 0.45f, 0.8f, 0.6f).ghost());
                blade.addAll(Shapes.chain(new Vector3f(side, 0.3f, 0), new Vector3f(side, 1.8f, 0), 0.18f));
            }
            blade.parts.subList(1, blade.parts.size()).forEach(Part::ghost);
            blades[i] = blade;
            orange[i] = bone().add(Part.box("orange_concrete", 0, 0, -0.14f, WIDTH, 0.14f, 0.1f).ghost());
            purple[i] = bone().add(Part.box("purple_concrete", 0, 0, -0.14f, WIDTH, 0.14f, 0.1f).ghost());
        }
        rails = bone();
        for (float side : new float[]{-WIDTH / 2 - 0.2f, WIDTH / 2 + 0.2f}) {
            rails.add(Part.box("iron_bars", side, 3.7f, (FROM + TO) / 2, 0.3f, 0.3f, FROM - TO).ghost());
            rails.add(Part.box("polished_blackstone_bricks", side, 1.85f, FROM, 0.6f, 3.7f, 0.6f).ghost());
            rails.add(Part.box("polished_blackstone_bricks", side, 1.85f, TO, 0.6f, 3.7f, 0.6f).ghost());
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDTH / 2 - 0.4f, 7);
    }

    private float speed() {
        return 0.45f * stage.speed();
    }

    private float zOf(int blade, int t) {
        return FROM - speed() * (t - at[blade]);
    }

    private static float height(boolean up) {
        return up ? 1.9f : 0.25f;
    }

    @Override
    public int duration() {
        return at[at.length - 1] + (int) Math.ceil((FROM - TO) / speed()) + 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(rails);
        for (int i = 0; i < blades.length; i++) {
            float z = zOf(i, t);
            float turned = turncoat[i] ? smooth((FLIP - z) / 2) : 1;
            float y = turncoat[i] ? lerp(height(!high[i]), height(high[i]), turned) : height(high[i]);
            boolean purpleNow = turncoat[i] && turned < 0.5f ? !high[i] : high[i];
            boolean out = z <= FROM && z >= TO;
            float shownAt = Math.max(TO, Math.min(FROM, z));
            Frame.State state = f.bone(blades[i]).at(0, y, shownAt);
            Frame.State low = f.bone(orange[i]).at(0, y, shownAt);
            Frame.State top = f.bone(purple[i]).at(0, y, shownAt);
            if (out) state.danger();
            else state.hide();
            if (!out || purpleNow) low.hide();
            if (!out || !purpleNow) top.hide();

            if (Math.abs(z - FROM) < speed() / 2) {
                f.sound(purpleNow ? "block.note_block.bell" : "block.note_block.basedrum", 0, 1.5f, FROM, 3f,
                        purpleNow ? 1.4f : 0.7f);
            }
            if (turncoat[i] && z <= FLIP && z + speed() > FLIP) {
                f.sound("block.piston.extend", 0, 1.5f, FLIP, 3f, 1.4f);
                f.particle("CRIT", 0, y, z, 20, 2f);
            }
            if (out && t % 3 == 0) f.dust(purpleNow ? 0xAA44FF : 0xFF8800, 0, y, z + 0.6f, 6, 2.5f, 1.1f);
        }
        if (t % 10 == 0 && t < stage.warn()) f.sound("block.tripwire.click_on", 0, 1, 6, 2f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < blades.length; i++) {
            float z = zOf(i, t);
            if (z > FROM || z < TO) continue;
            float ahead = z - me.pos.z;
            if (high[i] && ahead < 1.5f && ahead > -0.9f) return Coach.duck();
            if (!high[i] && ahead > -0.2f && (ahead - 0.45f) / speed() <= 2.6f) return Coach.jumpNow();
        }
        return new Coach(null, null, false, false, false, "Watch each blade: jump orange, sneak under purple");
    }
}
