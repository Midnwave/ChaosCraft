package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A moth that eats the gaol's iron, on wings of chain mail. It beats rust out over the flagstones in a
 * chequerboard, black squares then white, swoops across you in a curve, and opens the eyes on its wings:
 * look away. Its trick: it will follow a light. Take up the lantern and lead it into the furnace. Times
 * match the cc_rust_moth model.
 */
public class RustMoth extends Fiend {
    private static final float TILE = 2.7f, HIGH = 1.4f;

    private final Bone[] blacks = new Bone[5], whites = new Bone[4];
    private Bone furnace, lantern;

    private UUID holder;
    private float furnaceX, furnaceZ, lanternX, lanternZ;
    private boolean burnt;
    private final List<float[]> bombs = new ArrayList<>();
    private final Bone[] falling = new Bone[2];

    @Override
    public String model() {
        return "cc_rust_moth";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("tiles", 1.4f, 3.0f), new Move("swoop", 1.3f, 3.0f), new Move("flare", 1.4f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "Take up the lantern and lead the moth into the furnace!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 5; i++) blacks[i] = tile("black_concrete", "polished_blackstone");
        for (int i = 0; i < 4; i++) whites[i] = tile("white_concrete", "calcite");
        furnace = bone();
        furnace.add(Part.box("polished_blackstone_bricks", -1.5f, 1.2f, 0, 0.8f, 2.4f, 1.4f).ghost());
        furnace.add(Part.box("polished_blackstone_bricks", 1.5f, 1.2f, 0, 0.8f, 2.4f, 1.4f).ghost());
        furnace.add(Part.box("polished_blackstone_bricks", 0, 2.9f, 0, 3.8f, 1.0f, 1.4f).ghost());
        furnace.add(Part.box("magma_block", 0, 0.14f, 0, 2.2f, 0.28f, 1.3f).ghost());
        furnace.add(Part.box("campfire", 0, 0.7f, 0, 1.6f, 1.4f, 1).ghost().glow(0xFF7020));
        furnace.add(Part.box("iron_bars", 0, 1.3f, 0.6f, 2.2f, 2.2f, 0.1f).ghost());
        lantern = bone();
        lantern.add(Part.box("lantern", 0, 0, 0, 1.3f, 1.3f, 1.3f).ghost().glow(0xFFD060));
        for (int i = 0; i < 2; i++) {
            falling[i] = bone();
            for (Part part : Shapes.orb("waxed_oxidized_copper", 0.45f)) falling[i].add(part.ghost());
        }
    }

    private Bone tile(String top, String edge) {
        Bone bone = bone();
        bone.add(Part.box(top, 0, 0.05f, 0, TILE - 0.45f, 0.06f, TILE - 0.45f).ghost());
        for (int side = -1; side <= 1; side += 2) {
            bone.add(Part.box(edge, side * (TILE - 0.3f) / 2, 0.07f, 0, 0.15f, 0.1f, TILE - 0.15f).ghost());
            bone.add(Part.box(edge, 0, 0.07f, side * (TILE - 0.3f) / 2, TILE - 0.45f, 0.1f, 0.15f).ghost());
        }
        return bone;
    }

    @Override
    protected float hover(int t) {
        Act act = act(t);
        float high = HIGH + 0.18f * sin(t * 0.21f);
        if (act.kind.equals("spawn")) return high + 3 * (1 - smooth((t - act.go) / (float) ticks(1.4f)));
        if (act.kind.equals("death")) return high * (1 - smooth((t - act.go) / (float) ticks(1.2f)));
        if (finished(act)) return 0;
        float u = act.set && t >= act.go ? seconds(act, t) : -1;
        if (act.kind.equals("swoop") && u >= 0) {
            return high - (HIGH - 0.2f) * smooth((u - 0.8f) / 0.5f) * (1 - smooth((u - 2.2f) / 0.5f));
        }
        return high;
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "swoop" -> beside(7);
            default -> beside(6);
        };
    }

    // ---- the moves ----

    /** The i'th square of the board round where you stood: black ones first, the middle one among them. */
    private Vector3f square(Act act, int column, int row) {
        return local(act.aim, act.yaw, column * TILE, row * TILE);
    }

    /** The swoop: from where it hangs, round through where you stood and out the far side. */
    private Vector3f curve(Act act, float k) {
        Vector3f from = act.origin, through = act.aim;
        float way = heading(from, through);
        Vector3f past = ahead(through, way, 4.5f);
        if (past.length() > ROAM) past.normalize().mul(ROAM);
        // The control point that makes the curve pass through the aim half way, bowed to one side
        float bend = 3.2f;
        float cx = 2 * through.x - (from.x + past.x) / 2, cz = 2 * through.z - (from.z + past.z) / 2;
        float half = 1 - k;
        float x = half * half * from.x + 2 * half * k * cx + k * k * past.x;
        float z = half * half * from.z + 2 * half * k * cz + k * k * past.z;
        float bow = bend * (float) Math.sin(Math.PI * 2 * k) * 0.5f;
        return new Vector3f(x - cos(way) * bow, 0, z + sin(way) * bow);
    }

    private float swept(float u) {
        return clamp01((u - 1.3f) / 1.0f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "tiles" -> {
                if (moment(act, t, 0.5f)) {
                    f.sound("entity.phantom.flap", pos.x, 3, pos.z, 4f, 0.5f);
                    f.notice("Black squares first, then white!", 0xD0D0D0);
                }
                for (float at : new float[]{1.4f, 2.1f}) {
                    if (!moment(act, t, at)) continue;
                    boolean black = at < 2;
                    f.sound("entity.ender_dragon.flap", pos.x, 3, pos.z, 4f, black ? 0.6f : 0.9f);
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 2f, black ? 1.4f : 1.8f);
                    for (int column = -1; column <= 1; column++) {
                        for (int row = -1; row <= 1; row++) {
                            if (((column + row & 1) == 0) != black) continue;
                            Vector3f c = square(act, column, row);
                            f.particle("LARGE_SMOKE", c.x, 0.4f, c.z, 10, 1);
                            f.particle("WAX_OFF", c.x, 1.0f, c.z, 6, 0.9f);
                        }
                    }
                }
            }
            case "swoop" -> {
                float k = swept(u);
                Vector3f at = curve(act, k);
                if (k > 0) {
                    pos.set(at);
                    face(curve(act, Math.min(1, k + 0.08f)), 40);
                }
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.swoop", pos.x, 3, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.3f)) f.sound("entity.phantom.bite", pos.x, 1, pos.z, 4f, 0.5f);
                if (k > 0 && k < 1) f.particle("WAX_OFF", pos.x, 0.6f, pos.z, 8, 1.2f);
            }
            case "flare" -> {
                if (moment(act, t, 0.3f)) f.notice("Look away from its eyes!", 0xC0A0FF);
                if (moment(act, t, 0.3f)) f.sound("block.beacon.power_select", pos.x, 3, pos.z, 4f, 1.8f);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.respawn_anchor.deplete", pos.x, 3, pos.z, 4f, 1.6f);
                    f.particle("FLASH", pos.x, 2.5f, pos.z, 2, 0);
                }
                if (u < 1.4f && t % 3 == 0) {
                    float side = 2.2f;
                    for (int s = -1; s <= 1; s += 2) {
                        Vector3f eye = local(pos, yaw, s * side, 0.6f);
                        f.particle("END_ROD", eye.x, height + 0.6f, eye.z, 3, 0.4f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "tiles" -> {
                boolean black = u >= 1.4f && u < 1.55f, white = u >= 2.1f && u < 2.25f;
                if (!black && !white) return;
                for (int column = -1; column <= 1; column++) {
                    for (int row = -1; row <= 1; row++) {
                        if (((column + row & 1) == 0) != black) continue;
                        Vector3f c = square(act, column, row);
                        hits.add(new Hit.Rect(c.x, c.z, TILE / 2 - 0.2f, TILE / 2 - 0.2f, act.yaw, 0, 2.4f));
                    }
                }
            }
            case "swoop" -> {
                if (u < 1.3f || u >= 2.3f) return;
                Vector3f at = curve(act, swept(u));
                hits.add(spotHit(at.x, at.z, 1.5f));
            }
            case "flare" -> {
                if (u >= 1.4f && u < 1.9f) {
                    hits.add(new Hit.Stare(act.origin.x, act.origin.z, act.origin.x, act.origin.z, 16));
                }
            }
            case "job" -> {
                for (float[] bomb : bombs) {
                    if (t >= bomb[0] && t < bomb[0] + 4) hits.add(spotHit(bomb[1], bomb[2], 1.5f));
                }
            }
            default -> {
            }
        }
    }

    /** The board is played square by square: onto the nearest white one, then the nearest black. */
    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        float u = act.set ? seconds(act, t) : -1;
        if (!act.kind.equals("tiles") || u < 0 || u >= 2.3f) return super.dodge(act, t, me);
        boolean black = u >= 1.58f;
        Vector3f best = null;
        float near = 99;
        for (int column = -1; column <= 1; column++) {
            for (int row = -1; row <= 1; row++) {
                if (((column + row & 1) == 0) != black) continue;
                Vector3f c = square(act, column, row);
                if (Math.hypot(c.x, c.z) > YARD - 0.7f) continue;
                float away = me.distanceXZ(c.x, c.z);
                if (away < near) {
                    near = away;
                    best = c;
                }
            }
        }
        if (best == null) return super.dodge(act, t, me);
        return Coach.run(best.x, best.z, black ? "Now a black square" : "Onto a white square");
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Rect;
    }

    // ---- the job: lead it into the fire ----

    @Override
    protected void begin(Act act, Frame f) {
        burnt = false;
        holder = null;
        bombs.clear();
        // The furnace opens across the yard from you and the lantern lies off to one side
        float way = heading(new Vector3f(), stage.target.pos) + (float) Math.PI;
        furnaceX = sin(way) * 7.6f;
        furnaceZ = cos(way) * 7.6f;
        float side = way + (stage.random.nextBoolean() ? 1.7f : -1.7f);
        lanternX = sin(side) * 7;
        lanternZ = cos(side) * 7;
    }

    private Actor carrier() {
        for (Actor actor : stage.actors) {
            if (actor.id.equals(holder)) return actor;
        }
        return null;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor carrying = carrier();
        if (carrying == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(lanternX, lanternZ) <= 1.3f) {
                    holder = actor.id;
                    carrying = actor;
                    f.sound("block.lantern.break", lanternX, 1, lanternZ, 3f, 0.8f);
                    f.notice("It follows the light: draw it through the furnace!", 0xFFD060);
                    break;
                }
            }
        }
        if (carrying != null) {
            lanternX = carrying.pos.x;
            lanternZ = carrying.pos.z;
        }
        // It flutters after the light, never faster than you can lead it
        float dx = lanternX - pos.x, dz = lanternZ - pos.z, far = (float) Math.hypot(dx, dz);
        if (carrying != null && far > 1.2f && t >= act.go) {
            float step = Math.min(0.13f * speed, far - 1.2f);
            pos.x += dx / far * step;
            pos.z += dz / far * step;
            animate("walk", act.go);
        }
        if (Math.hypot(pos.x - furnaceX, pos.z - furnaceZ) < 2.0f && carrying != null) {
            burnt = true;
            pos.set(furnaceX, 0, furnaceZ);
            f.sound("item.firecharge.use", furnaceX, 1, furnaceZ, 4f, 0.5f);
            f.particle("FLAME", furnaceX, 1.6f, furnaceZ, 90, 1.6f);
            f.particle("LAVA", furnaceX, 1.2f, furnaceZ, 30, 1.2f);
        }
        // Clots of rust shaken off its wings
        if (t >= act.go + stage.warn() - ticks(1.4f) && (bombs.isEmpty() || t >= bombs.getLast()[0] + ticks(0.4f))) {
            Vector3f on = stage.target.pos;
            bombs.add(new float[]{t + ticks(1.6f), on.x, on.z});
            replan();
        }
        for (float[] bomb : bombs) {
            if (t == (int) bomb[0]) {
                f.sound("block.anvil.land", bomb[1], 0, bomb[2], 2f, 1.5f);
                f.particle("WAX_OFF", bomb[1], 0.5f, bomb[2], 20, 1);
            }
        }
    }

    @Override
    protected boolean done() {
        return burnt;
    }

    @Override
    protected void jobFacing(Act act, int t) {
        Actor carrying = carrier();
        face(carrying == null ? stage.target.pos : carrying.pos, 12);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (holder == null) return Coach.run(lanternX, lanternZ, "Take up the lantern");
        if (!holder.equals(me.id)) return Coach.NONE;
        // Stand so the furnace is between it and you
        float dx = furnaceX - pos.x, dz = furnaceZ - pos.z, far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float x = furnaceX + dx / far * 2.6f, z = furnaceZ + dz / far * 2.6f;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.8f) {
            x *= (YARD - 0.8f) / out;
            z *= (YARD - 0.8f) / out;
        }
        return Coach.run(x, z, "Draw it through the fire").lookingAt(furnaceX, furnaceZ);
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 6 == 0) f.sound("entity.phantom.flap", pos.x, 2, pos.z, 2f, 0.6f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (t < act.go + ticks(1.4f) && t % 3 == 0) f.particle("WAX_OFF", pos.x, 2 + height, pos.z, 12, 2);
        if (moment(act, t, 0.2f)) f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 4f, 0.5f);
        if (moment(act, t, 1.2f)) f.sound("entity.ender_dragon.flap", pos.x, 3, pos.z, 4f, 0.7f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        boolean board = act.kind.equals("tiles") && act.set && u < 2.35f;
        int black = 0, white = 0;
        for (int column = -1; column <= 1; column++) {
            for (int row = -1; row <= 1; row++) {
                boolean dark = (column + row & 1) == 0;
                Frame.State tile = f.bone(dark ? blacks[black++] : whites[white++]);
                // The black squares go once they have struck; the white stay for theirs
                if (!board || dark && u >= 1.6f) {
                    tile.hide();
                    continue;
                }
                Vector3f c = square(act, column, row);
                float due = dark ? 1.4f : 2.1f;
                float jump = u >= due && u < due + 0.15f ? 0.35f : u > due - 0.5f && t % 4 < 2 ? 0.08f : 0;
                tile.at(c.x, jump, c.z).rotY(act.yaw);
            }
        }
        if (act.kind.equals("swoop") && act.set && u < 1.5f) {
            Vector3f before = curve(act, 0);
            for (int i = 1; i <= 8; i++) {
                Vector3f next = curve(act, i / 8f);
                strip(f, RED, before.x, before.z, next.x, next.z, 1.6f);
                before = next;
            }
        }
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) + 20) {
            f.bone(furnace).at(furnaceX, 0, furnaceZ).rotY(Math.atan2(-furnaceX, -furnaceZ));
            if (t % 4 == 0) f.particle("FLAME", furnaceX, 0.8f, furnaceZ, 6, 0.6f);
        } else {
            f.bone(furnace).hide();
        }
        if (on) {
            boolean held = holder != null;
            f.bone(lantern).at(lanternX, held ? 2.7f : 0.7f + 0.15f * sin(t * 0.3f), lanternZ).rotY(t * 0.07f);
            if (!held) loop(f, SAFE, lanternX, lanternZ, 1.2f);
            else loop(f, SAFE, furnaceX, furnaceZ, 2.0f);
        } else {
            f.bone(lantern).hide();
        }
        int used = 0;
        for (float[] bomb : bombs) {
            float left = bomb[0] - t;
            if (!on || left < 0 || left > 10 || used >= 2) continue;
            f.bone(falling[used++]).at(bomb[1], 0.4f + left * 0.55f, bomb[2]).rotY(left * 0.5f);
        }
        for (int i = used; i < 2; i++) f.bone(falling[i]).hide();
    }

    @Override
    protected int[] stripCount() {
        return new int[]{10, 0, 0, 0};
    }
}
