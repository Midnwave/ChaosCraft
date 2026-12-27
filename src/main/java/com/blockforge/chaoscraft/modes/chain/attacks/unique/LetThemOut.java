package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;
import java.util.UUID;

/**
 * The turnkey has left his key on its hook. Take it round the cells and turn each lock while they come
 * after it. Let every prisoner out before the guard changes. The more irons the key's holder carries, the
 * faster he gains.
 */
public class LetThemOut extends CellTask {
    private static final float CELLS = 8.2f, DOOR = 6.4f;
    private static final int TURN = 14;

    private Bone hookPost, key, turnkey;
    private Bone[] cell, gate;
    private Convict[] held;
    private float[][] spot;
    private int[] progress, openedAt;
    private float hx, hz, tx, tz, tyaw;
    private UUID holder;
    private int cells, open, resting;

    @Override
    protected void make() {
        cells = Math.round(stage.option("cells"));
        double turned = stage.random.nextDouble() * Math.PI * 2;
        cell = new Bone[cells];
        gate = new Bone[cells];
        held = new Convict[cells];
        spot = new float[cells][];
        progress = new int[cells];
        openedAt = new int[cells];
        for (int i = 0; i < cells; i++) {
            double a = turned + Math.PI * 2 * i / cells;
            spot[i] = new float[]{sin(a) * CELLS, cos(a) * CELLS, (float) a};
            cell[i] = bone();
            Irons.cell(cell[i], 1.2f, 2.6f);
            gate[i] = bone();
            Irons.bars(gate[i], 0, 0, 2.4f, 0, 2.5f, 0.48f);
            Irons.box(gate[i], "gold_block", 2.1f, 1.2f, -0.1f, 0.34f, 0.4f, 0.16f).glow(0xFFD24A);
            held[i] = new Convict(this::bone, "orange_concrete");
        }
        double h = turned + Math.PI / cells;
        hx = sin(h) * 4.2f;
        hz = cos(h) * 4.2f;
        tx = -sin(h) * 9.4f;
        tz = -cos(h) * 9.4f;
        hookPost = bone();
        Irons.post(hookPost, 0, 0, 1.9f, 0.22f);
        Irons.box(hookPost, "iron_block", 0.35f, 1.75f, 0, 0.6f, 0.1f, 0.1f);
        key = bone();
        Irons.key(key, 0.9f);
        turnkey = bone();
        Irons.warder(turnkey, 0.95f);
    }

    @Override
    protected int window() {
        return real(150 + cells * 115);
    }

    @Override
    protected String task() {
        return "Take the key and open every cell!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    private Actor holding() {
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) return actor;
        return null;
    }

    private float[] door(int i) {
        return new float[]{spot[i][0] * DOOR / CELLS, spot[i][1] * DOOR / CELLS};
    }

    private float speed() {
        Actor prey = holding() == null ? stage.target : holding();
        return Math.min(0.12f, (stage.option("turnkey-speed") + 0.01f * Math.min(2, stage.stacks(prey))) * stage.speed());
    }

    private float[] turnkeyAt(int ahead) {
        Actor prey = holding() == null ? stage.target : holding();
        float dx = prey.pos.x - tx, dz = prey.pos.z - tz;
        float far = (float) Math.hypot(dx, dz);
        float go = Math.min(far, speed() * Math.max(0, ahead - resting));
        return far < 0.01f ? new float[]{tx, tz} : new float[]{tx + dx / far * go, tz + dz / far * go};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        float[] next = turnkeyAt(1);
        if (next[0] != tx || next[1] != tz) tyaw = (float) Math.atan2(next[0] - tx, next[1] - tz);
        tx = next[0];
        tz = next[1];
        if (resting > 0) resting--;
        else {
            for (Actor actor : stage.actors) {
                // Having laid hands on someone, he stops to catch his breath
                if (actor.distanceXZ(tx, tz) <= 1.2f) resting = 45;
            }
        }
        Actor carrier = holding();
        if (carrier == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(hx, hz) > 1.4f || actor.air > 1.3f) continue;
                holder = actor.id;
                f.sound("item.armor.equip_iron", hx, 1, hz, 3f, 1.5f);
                break;
            }
            return;
        }
        for (int i = 0; i < cells; i++) {
            if (progress[i] >= TURN) continue;
            float[] d = door(i);
            if (carrier.distanceXZ(d[0], d[1]) > 1.5f) continue;
            progress[i]++;
            if (progress[i] % 4 == 0) f.sound("block.tripwire.click_on", d[0], 1, d[1], 3f, 0.8f + progress[i] * 0.05f);
            if (progress[i] >= TURN) {
                open++;
                openedAt[i] = t;
                f.sound("block.iron_door.open", d[0], 1, d[1], 3f, 0.8f);
                f.particle("HAPPY_VILLAGER", spot[i][0], 2.4f, spot[i][1], 14, 0.8f);
            }
        }
    }

    @Override
    protected boolean done() {
        return open >= cells;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        if (resting > 0 && t - now < resting) return;
        float[] at = turnkeyAt(t - now);
        out.add(new Hit.Circle(at[0], at[1], 0.9f, 0, 2.6f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        for (int i = 0; i < cells; i++) {
            float a = spot[i][2];
            f.bone(cell[i]).at(spot[i][0], sink, spot[i][1]).rotY(a);
            boolean freed = progress[i] >= TURN;
            float swing = freed ? smooth((t - openedAt[i]) / 10f) : 0;
            // The door hangs from the left post and swings out into the yard
            float hingeX = spot[i][0] - cos(a) * 1.2f - sin(a) * 1.2f;
            float hingeZ = spot[i][1] + sin(a) * 1.2f - cos(a) * 1.2f;
            f.bone(gate[i]).at(hingeX, sink, hingeZ).rotY(a + swing * 1.9);
            int since = freed ? t - openedAt[i] : 0;
            float out = Math.min(14, since) * 0.18f, away = Math.max(0, since - 14) * 0.15f;
            float x = spot[i][0] - sin(a) * out + cos(a) * away, z = spot[i][1] - cos(a) * out - sin(a) * away;
            float y = sink - (away > 3 ? (away - 3) * 1.5f : 0);
            held[i].pose(f, x, y, z, (float) (a + Math.PI - (away > 0 ? Math.PI / 2 : 0)), freed ? sin(t * 0.7) : 0);
            if (!freed && progress[i] > 0 && t % 3 == 0) {
                float[] d = door(i);
                for (int k = 0; k < progress[i]; k++) {
                    double b = Math.PI * 2 * k / TURN;
                    f.dust(0x60FF60, d[0] + sin(b), 0.2f, d[1] + cos(b), 1, 0, 1.2f);
                }
            }
        }
        f.bone(hookPost).at(hx, sink, hz);
        Actor carrier = holding();
        if (carrier != null) f.bone(key).at(carrier.pos.x, carrier.pos.y + 2.4f, carrier.pos.z).rotY(t * 0.15);
        else f.bone(key).at(hx + 0.6f, 1.2f + 0.08f * sin(t * 0.2) + sink, hz).rotX(Math.PI / 2);
        float slump = resting > 0 ? 0.35f : 0;
        f.bone(turnkey).at(tx, sink, tz).rotY(tyaw).rotX(slump);
        if (t >= stage.warn() && t % 12 == 0 && resting == 0 && !succeeded()) {
            f.sound("entity.iron_golem.step", tx, 0, tz, 3f, 0.8f);
        }
        if (t % 4 == 0 && !succeeded() && t >= stage.warn()) f.particle("SMOKE", tx, 0.2f, tz, 4, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        if (holder == null) return Coach.run(hx, hz, "Take the key");
        if (!holder.equals(me.id)) return Coach.NONE;
        int best = -1;
        for (int i = 0; i < cells; i++) {
            if (progress[i] >= TURN) continue;
            if (best < 0 || progress[i] > progress[best]
                    || progress[i] == progress[best] && me.distanceXZ(door(i)[0], door(i)[1])
                    < me.distanceXZ(door(best)[0], door(best)[1])) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        float[] d = door(best);
        return Coach.run(d[0], d[1], "Turn the lock");
    }
}
