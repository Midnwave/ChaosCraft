package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/** A run of blades down a track: low orange ones to jump, high purple ones to sneak under. */
public class GuillotineRhythm extends DodgeScript {
    private static final float FROM = 18;
    private static final float TO = -14;
    private static final float WIDTH = 8;

    private Bone[] blades;
    private boolean[] high;
    private Bone rails;

    @Override
    protected void build() {
        int count = Math.round(stage.option("blades"));
        blades = new Bone[count];
        high = new boolean[count];
        for (int i = 0; i < count; i++) {
            high[i] = i == 1 || (i > 1 && stage.random.nextBoolean());
            float y = high[i] ? 1.9f : 0.25f;
            Bone blade = bone();
            blade.add(Part.box("iron_block", 0, y, 0, WIDTH, 0.5f, 0.22f));
            blade.add(Part.box(high[i] ? "purple_concrete" : "orange_concrete", 0, y, -0.14f, WIDTH, 0.14f, 0.1f).ghost());
            for (int tooth = 0; tooth < 7; tooth++) {
                blade.add(Part.box("light_gray_concrete", -3f + tooth, y, -0.22f, 0.3f, 0.3f, 0.3f)
                        .rotY(Math.PI / 4).ghost());
            }
            for (float side : new float[]{-WIDTH / 2 - 0.2f, WIDTH / 2 + 0.2f}) {
                blade.add(Part.box("polished_blackstone", side, y, 0, 0.45f, 0.8f, 0.6f).ghost());
                blade.addAll(Shapes.chain(new Vector3f(side, y + 0.3f, 0), new Vector3f(side, 3.6f, 0), 0.18f));
            }
            blade.parts.subList(1, blade.parts.size()).forEach(Part::ghost);
            blades[i] = blade;
        }
        rails = bone();
        for (float side : new float[]{-WIDTH / 2 - 0.2f, WIDTH / 2 + 0.2f}) {
            rails.add(Part.box("iron_bars", side, 3.7f, (FROM + TO) / 2, 0.3f, 0.3f, FROM - TO).ghost());
            rails.add(Part.box("polished_blackstone_bricks", side, 1.85f, FROM, 0.6f, 3.7f, 0.6f).ghost());
            rails.add(Part.box("polished_blackstone_bricks", side, 1.85f, TO, 0.6f, 3.7f, 0.6f).ghost());
            rails.add(Part.box("orange_stained_glass", side, 0.04f, (FROM + TO) / 2, 0.2f, 0.06f, FROM - TO).ghost());
        }
    }

    private float speed() {
        return 0.45f * stage.speed();
    }

    private int spacing() {
        return Math.max(15, Math.round(18 / stage.speed()));
    }

    private float zOf(int blade, int t) {
        return FROM - speed() * (t - stage.warn() - blade * spacing());
    }

    @Override
    public int duration() {
        return stage.warn() + (blades.length - 1) * spacing() + (int) Math.ceil((FROM - TO) / speed()) + 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(rails);
        for (int i = 0; i < blades.length; i++) {
            float z = zOf(i, t);
            Frame.State state = f.bone(blades[i]).at(0, 0, Math.max(TO, Math.min(FROM, z)));
            if (z > FROM || z < TO) state.hide();
            else state.danger();
            if (Math.abs(z - FROM) < speed() / 2) {
                f.sound(high[i] ? "block.note_block.bell" : "block.note_block.basedrum", 0, 1.5f, FROM, 3f, high[i] ? 1.4f : 0.7f);
            }
            if (z <= FROM && z >= TO && t % 3 == 0) {
                f.dust(high[i] ? 0xAA44FF : 0xFF8800, 0, high[i] ? 1.9f : 0.3f, z + 0.6f, 6, 2.5f, 1.1f);
            }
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
        return new Coach(null, null, false, false, false, "Jump orange, sneak under purple");
    }
}
