package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A grove of giant lollipops. One leans at you, creaks and falls flat; then its stick snaps off and
 * rolls across the floor. Read which one is leaning, get out of its shadow, hop the stick.
 */
public class LollipopTimber extends ZoneScript {
    private static final float YARD = 9;
    private static final float RING = 5;
    private static final float TALL = 4.8f;
    private static final float HEAD = 1.5f;
    private static final int ROLL = 18;

    private static final String[][] FLAVOURS = {
            {"red_concrete", "white_concrete"}, {"lime_concrete", "yellow_concrete"},
            {"magenta_concrete", "pink_concrete"}, {"orange_concrete", "yellow_concrete"},
            {"cyan_concrete", "white_concrete"}, {"purple_concrete", "light_blue_concrete"}};

    private static final class Fall {
        int lolly, from, impact, roll, side;
        float dx, dz;
    }

    private Bone[] sticks, heads;
    private Bone fence;
    private Rehearsal rehearsal;
    private final List<Fall> falls = new ArrayList<>();
    private int count, made, next;
    private float size, offset;

    @Override
    protected void build() {
        size = stage.size();
        count = Math.round(stage.option("lollies"));
        offset = (float) (stage.random.nextDouble() * Math.PI * 2);
        sticks = new Bone[6];
        heads = new Bone[6];
        for (int i = 0; i < 6; i++) {
            sticks[i] = bone().add(FluffyShapes.box("white_concrete", 0, TALL / 2, 0, 0.45f, TALL, 0.45f));
            heads[i] = bone();
            float r = HEAD * size;
            FluffyShapes.at(heads[i], FluffyShapes.turnX(Shapes.disc(FLAVOURS[i][0], r, 0.45f, 0, 5), Math.PI / 2),
                    0, TALL, 0);
            FluffyShapes.at(heads[i], FluffyShapes.turnX(Shapes.disc(FLAVOURS[i][1], r * 0.62f, 0.55f, 0, 4),
                    Math.PI / 2), 0, TALL, 0);
            FluffyShapes.at(heads[i], FluffyShapes.turnX(Shapes.disc(FLAVOURS[i][0], r * 0.3f, 0.65f, 0, 3),
                    Math.PI / 2), 0, TALL, 0);
            FluffyShapes.add(heads[i], "pink_wool", 0, TALL - r - 0.1f, 0, 0.8f, 0.25f, 0.55f);
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
        next = stage.warn() - 6;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int gap() {
        return Math.round(32 / stage.speed());
    }

    @Override
    public int duration() {
        return stage.warn() + count * gap() + 90;
    }

    private float bx(int i) {
        return sin(offset + i * Math.PI / 3) * RING;
    }

    private float bz(int i) {
        return cos(offset + i * Math.PI / 3) * RING;
    }

    private Fall busy(int lolly, int t) {
        for (int i = falls.size() - 1; i >= 0; i--) {
            Fall fall = falls.get(i);
            if (fall.lolly == lolly && t < fall.roll + ROLL + 30) return fall;
        }
        return null;
    }

    /** Leans the nearest free lollipop at the target. */
    private void topple(int t, int skip) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        int best = -1;
        float near = Float.MAX_VALUE;
        for (int i = 0; i < 6; i++) {
            if (i == skip || busy(i, t) != null) continue;
            float d = Math.abs((float) Math.hypot(x - bx(i), z - bz(i)) - TALL);
            if (d < near) {
                near = d;
                best = i;
            }
        }
        if (best < 0) return;
        Fall fall = new Fall();
        fall.lolly = best;
        fall.from = t;
        fall.impact = t + Math.max(30, Math.round(36 / stage.speed()));
        fall.roll = fall.impact + 18;
        float dx = x - bx(best), dz = z - bz(best), length = (float) Math.hypot(dx, dz);
        fall.dx = length < 0.1f ? -bx(best) / RING : dx / length;
        fall.dz = length < 0.1f ? -bz(best) / RING : dz / length;
        falls.add(fall);
        replan();
    }

    private float rollSpeed() {
        return Math.max(0.28f, Math.min(0.4f, 0.3f * stage.speed()));
    }

    /** Two sticks can roll at once, so each way out is rehearsed before it is taken. */
    @Override
    public Coach coach(int t, Actor me) {
        if (rehearsal == null) rehearsal = new Rehearsal(this::at);
        return rehearsal.coach(t, me, fence(t));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Fall fall : falls) {
            float x = bx(fall.lolly), z = bz(fall.lolly);
            if (t >= fall.impact && t <= fall.impact + 2) {
                float tipX = x + fall.dx * TALL, tipZ = z + fall.dz * TALL;
                hits.add(new Hit.Circle(tipX, tipZ, HEAD * size, 0, 2.2f));
                hits.add(new Hit.Lane(x, z, tipX, tipZ, 0.9f, 0, 2.2f));
            }
            if (fall.side != 0 && t > fall.roll && t <= fall.roll + ROLL) {
                float out = (t - fall.roll) * rollSpeed() * fall.side;
                float ox = fall.dz * out, oz = -fall.dx * out;
                float long0 = TALL - HEAD * size;
                hits.add(new Hit.Lane(x + ox + fall.dx * 0.4f, z + oz + fall.dz * 0.4f, x + ox + fall.dx * long0,
                        z + oz + fall.dz * long0, 0.45f, 0, 0.55f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int warn = stage.warn();
        if (made < count && t >= next) {
            int before = falls.size();
            topple(t, -1);
            // The last one brings a friend
            if (made == count - 1 && falls.size() > before) topple(t + 6, falls.get(before).lolly);
            made++;
            next = t + gap();
            if (made == count) f.notice("Two at once!", 0xFF4F9A);
        }
        for (Fall fall : falls) {
            float x = bx(fall.lolly), z = bz(fall.lolly);
            // The snapped stick twitches toward the side it is going to roll to
            if (t == fall.impact + 2) {
                float across = (stage.target.pos.x - x) * fall.dz - (stage.target.pos.z - z) * fall.dx;
                fall.side = across >= 0 ? 1 : -1;
                replan();
                f.sound("block.bamboo_wood.break", x, 0, z, 2f, 0.7f);
            }
            if (fall.side != 0 && t < fall.roll && t % 3 == 0) {
                for (int k = 1; k <= 3; k++) {
                    float ox = fall.dz * k * 1.2f * fall.side, oz = -fall.dx * k * 1.2f * fall.side;
                    f.dust(0xFFFFFF, x + ox + fall.dx * 2, 0.15f, z + oz + fall.dz * 2, 3, 0.1f, 1.4f);
                }
            }
        }

        float grow = smooth(t / 16f);
        for (int i = 0; i < 6; i++) {
            float x = bx(i), z = bz(i);
            Frame.State stick = f.bone(sticks[i]).at(x, 0, z), head = f.bone(heads[i]).at(x, 0, z);
            Fall fall = busy(i, t);
            if (fall == null) {
                Fall old = null;
                for (Fall past : falls) if (past.lolly == i) old = past;
                float back = old == null ? grow : smooth((t - old.roll - ROLL - 30) / 12f);
                float facing = (float) Math.atan2(-x, -z);
                stick.rotY(facing).scale(back);
                head.rotY(facing).scale(back);
                continue;
            }
            float heading = (float) Math.atan2(fall.dx, fall.dz);
            int drop = fall.impact - t;
            float lean;
            if (drop > 10) {
                float wobble = sin((t - fall.from) * 0.9) * 0.05f;
                lean = 0.28f * smooth((t - fall.from) / 14f) + wobble;
            } else if (drop > 0) {
                float k = 1 - drop / 10f;
                lean = lerp(0.28f, (float) Math.PI / 2, k * k);
            } else {
                lean = (float) Math.PI / 2;
            }
            float sunk = -smooth((t - fall.roll - 4) / 12f) * 2.4f;
            head.at(x, t < fall.roll + 4 ? 0.1f : sunk, z).rotY(heading).rotX(lean);
            if (fall.side != 0 && t > fall.roll) {
                float out = Math.min(ROLL, t - fall.roll) * rollSpeed() * fall.side;
                stick.at(x + fall.dz * out, 0.25f, z - fall.dx * out);
                stick.rot.rotationY(heading).rotateX((float) Math.PI / 2).rotateY(out * 4);
                if (t > fall.roll + ROLL) stick.hide();
            } else {
                stick.at(x, t >= fall.impact ? 0.25f : 0, z).rotY(heading).rotX(lean);
                if (fall.side != 0) {
                    float twitch = Math.abs(sin((t - fall.impact) * 0.8)) * 0.25f * fall.side;
                    stick.at(x + fall.dz * twitch, 0.25f, z - fall.dx * twitch);
                    stick.danger();
                }
            }
            if (drop > 0) stick.danger();

            float tipX = x + fall.dx * TALL, tipZ = z + fall.dz * TALL;
            if (t == fall.from) {
                f.sound("block.ladder.step", x, 2, z, 3f, 0.5f);
                f.sound("block.note_block.bass", x, 2, z, 2f, 0.6f);
            }
            if (t == fall.impact) {
                f.sound("block.amethyst_block.break", tipX, 0, tipZ, 3f, 0.7f);
                f.sound("entity.generic.explode", tipX, 0, tipZ, 1f, 1.5f);
                f.particle("CRIT", tipX, 0.4f, tipZ, 30, 1.4f);
                FluffyShapes.confetti(f, tipX, 0.5f, tipZ, 1.4f, 8);
            }
        }
        if (t == 2) {
            f.sound("block.bubble_column.upwards_inside", 0, 1, 0, 3f, 1.4f);
            f.notice("Watch which one leans", 0xFF4F9A);
        }
        if (t == duration() - 8) f.sound("entity.player.levelup", 0, 2, 0, 1f, 1.6f);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
