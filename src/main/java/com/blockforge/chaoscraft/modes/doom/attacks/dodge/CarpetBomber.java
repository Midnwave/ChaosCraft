package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A heavy bomber lays a carpet across the yard, row after row. Each row has one true gap to stand in.
 * The tempting gap close to you is a dud: its bomb is only slow, and goes off a moment later.
 */
public class CarpetBomber extends DoomZones {
    private static final int ROWS = 5;
    private static final float HALF = 9;
    private static final float DEPTH = 3.6f;

    private Bone plane, leftProps, rightProps;
    private Bone[][] bombs;
    private Bone[] duds;
    private float[][] clean, trap;

    @Override
    protected void build() {
        int passes = Math.round(stage.option("passes"));
        clean = new float[passes][];
        trap = new float[passes][];
        plane = bone();
        plane.add(Kit.block("green_terracotta", 0, 0, 0, 1.8f, 1.8f, 9));
        plane.add(Kit.block("green_terracotta", 0, 0, 0, 1.75f, 1.75f, 8.9f).rotZ(Math.PI / 4));
        plane.add(Kit.block("black_stained_glass", 0, 0.3f, 4.8f, 1.2f, 0.9f, 0.9f));
        plane.add(Kit.block("green_terracotta", 0, 0, 0.6f, 15, 0.3f, 2.4f));
        plane.add(Kit.block("green_terracotta", 0, 0.2f, -4.4f, 5.5f, 0.2f, 1.4f));
        plane.add(Kit.block("red_concrete", 0, 1.6f, -4.6f, 0.2f, 2.4f, 1.4f));
        for (float x : new float[]{-5.2f, -2.8f, 2.8f, 5.2f}) {
            plane.add(Kit.block("blackstone", x, -0.35f, 1.4f, 0.9f, 0.9f, 2.2f));
        }
        for (float x : new float[]{-6.3f, 6.3f}) plane.add(Kit.block("white_concrete", x, 0.18f, 0.6f, 1.2f, 0.08f, 1.2f).rotY(0.78));
        leftProps = bone();
        rightProps = bone();
        for (float[] side : new float[][]{{-4, -1}, {4, 1}}) {
            Bone props = side[1] < 0 ? leftProps : rightProps;
            for (float x : new float[]{-1.2f, 1.2f}) {
                props.add(Kit.block("iron_block", x, 0, 0, 0.18f, 2.2f, 0.08f));
                props.add(Kit.block("iron_block", x, 0, 0, 2.2f, 0.18f, 0.08f));
            }
        }
        bombs = new Bone[ROWS][6];
        duds = new Bone[ROWS];
        for (int r = 0; r < ROWS; r++) {
            for (int i = 0; i < 6; i++) bombs[r][i] = bomb("coal_block", "yellow_concrete");
            duds[r] = bomb("iron_block", "red_concrete");
        }
        rail(fence(0));
    }

    private Bone bomb(String body, String band) {
        Bone bomb = bone();
        bomb.add(Kit.block(body, 0, 0.8f, 0, 0.7f, 1.3f, 0.7f));
        bomb.add(Kit.block(body, 0, 0.8f, 0, 0.69f, 1.29f, 0.69f).rotY(Math.PI / 4));
        bomb.add(Kit.block(band, 0, 0.6f, 0, 0.78f, 0.2f, 0.78f));
        bomb.add(Kit.block("netherite_block", 0, 1.65f, 0, 0.9f, 0.4f, 0.12f));
        bomb.add(Kit.block("netherite_block", 0, 1.65f, 0, 0.12f, 0.4f, 0.9f));
        return bomb;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int apart() {
        return ticks(76);
    }

    private int locks(int p) {
        return Math.max(1, stage.warn() - ticks(30)) + p * apart();
    }

    private int blows(int p, int row) {
        return locks(p) + ticks(34) + row * ticks(6);
    }

    private int late() {
        return ticks(14);
    }

    private float gap() {
        return Math.max(2.4f, stage.option("gap-width") / stage.size());
    }

    @Override
    public int duration() {
        return blows(clean.length - 1, ROWS - 1) + late() + 14;
    }

    /** Turns a spot given across and along the bomber's path into the yard's x and z. */
    private float[] spot(int p, float across, float along) {
        return p % 2 == 0 ? new float[]{across, along} : new float[]{along, -across};
    }

    private float rowAlong(int p, int row) {
        float along = -HALF + 1.8f + row * DEPTH;
        return p % 4 < 2 ? along : -along;
    }

    private void strip(List<Hit> hits, int p, int row, float from, float to) {
        if (to - from < 0.05f) return;
        float[] at = spot(p, (from + to) / 2, rowAlong(p, row));
        float half = (to - from) / 2;
        float deep = DEPTH / 2 - 0.05f;
        hits.add(new Hit.Rect(at[0], at[1], p % 2 == 0 ? half : deep, p % 2 == 0 ? deep : half, 0, 0, 3));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float half = gap() / 2;
        for (int p = 0; p < clean.length; p++) {
            if (clean[p] == null) continue;
            for (int row = 0; row < ROWS; row++) {
                int since = t - blows(p, row);
                float g = clean[p][row], d = trap[p][row];
                if (since >= 0 && since < 2) {
                    float low = Math.min(g, d), high = Math.max(g, d);
                    strip(hits, p, row, -HALF - 0.5f, low - half);
                    strip(hits, p, row, low + half, high - half);
                    strip(hits, p, row, high + half, HALF + 0.5f);
                }
                if (since >= late() && since < late() + 2) strip(hits, p, row, d - half, d + half);
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF5500;
    }

    private void aim(int p) {
        clean[p] = new float[ROWS];
        trap[p] = new float[ROWS];
        float mine = p % 2 == 0 ? stage.target.pos.x : -stage.target.pos.z;
        float at = Math.max(-6, Math.min(6, mine + (stage.random.nextBoolean() ? 3.8f : -3.8f)));
        for (int r = 0; r < ROWS; r++) {
            at = Math.max(-7, Math.min(7, at + stage.random.nextFloat() * 2.4f - 1.2f));
            clean[p][r] = at;
            float fake = Math.max(-7.5f, Math.min(7.5f, mine + stage.random.nextFloat() * 1.6f - 0.8f));
            if (Math.abs(fake - at) < 3) fake = at > 0 ? at - 3.6f : at + 3.6f;
            trap[p][r] = fake;
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        int pass = 0;
        while (pass < clean.length - 1 && t >= locks(pass + 1)) pass++;
        if (t == locks(pass)) {
            aim(pass);
            replan();
            sound(f, "block.note_block.didgeridoo", stage.target.pos.x, stage.target.pos.z, 3f, 0.5f);
            sound(f, "entity.phantom.flap", stage.target.pos.x, stage.target.pos.z, 3f, 0.5f);
            if (pass == 0) f.notice("The close gap is a dud!", 0xFFAA33);
        }
        float u = (t - locks(pass)) / (float) apart();
        float along = lerp(-28, 34, u);
        if (pass % 4 >= 2) along = -along;
        float[] at = spot(pass, 0, along);
        float yaw = (pass % 2 == 0 ? 0 : Kit.PI / 2) + (pass % 4 < 2 ? 0 : Kit.PI);
        float height = 13 + sin(t * 0.09) * 0.25f;
        put(f, plane, at[0], height, at[1]).rotY(yaw);
        for (int side = -1; side <= 1; side += 2) {
            Bone props = side < 0 ? leftProps : rightProps;
            put(f, props, at[0] + cos(yaw) * side * 4 + sin(yaw) * 2.6f, height - 0.35f,
                    at[1] - sin(yaw) * side * 4 + cos(yaw) * 2.6f).rotY(yaw).rotZ(t * 1.3 * side);
        }
        if (t % 16 == 0) sound(f, "entity.minecart.riding", at[0], at[1], 3f, 0.5f);

        for (int row = 0; row < ROWS; row++) {
            int blow = blows(pass, row);
            int falling = blow - ticks(18);
            boolean aimed = clean[pass] != null;
            float fall = clamp01((t - falling) / (float) (blow - falling));
            float y = 12 * (1 - fall * fall);
            // Six bombs spread over everything in the row but the two gaps
            for (int i = 0; i < 6; i++) {
                Frame.State bomb = put(f, bombs[row][i], 0, 0, 0);
                float across = -7.6f + i * 3.04f;
                boolean inGap = !aimed || Math.abs(across - clean[pass][row]) < gap() / 2 + 0.5f
                        || Math.abs(across - trap[pass][row]) < gap() / 2 + 0.5f;
                if (inGap || t < falling || t >= blow) {
                    bomb.hide();
                    continue;
                }
                float[] spot = spot(pass, across, rowAlong(pass, row));
                bomb.pos.set(spot[0], ground + y, spot[1]);
                bomb.rotY(t * 0.2);
            }
            Frame.State dud = put(f, duds[row], 0, 0, 0);
            if (!aimed || t < falling || t >= blow + late()) {
                dud.hide();
            } else {
                float[] spot = spot(pass, trap[pass][row], rowAlong(pass, row));
                dud.pos.set(spot[0], ground + (t < blow ? y : 0), spot[1]);
                if (t >= blow) {
                    dud.rotZ(0.5 + sin(t * 1.7) * 0.12);
                    burst(f, "SMOKE", spot[0], 1.6f, spot[1], 3, 0.15f);
                    if (t % 4 == 0) {
                        sound(f, "block.lever.click", spot[0], spot[1], 2f, 1.6f);
                        dust(f, 0xFF0000, spot[0], 1.8f, spot[1], 4, 0.3f, 1.5f);
                    }
                }
            }
            if (!aimed) continue;
            boolean dudBlows = t == blow + late();
            if (t == blow || dudBlows) {
                for (float across = -8; across <= 8; across += 2) {
                    boolean here = dudBlows ? Math.abs(across - trap[pass][row]) < 1.4f
                            : Math.abs(across - clean[pass][row]) > gap() / 2
                            && Math.abs(across - trap[pass][row]) > gap() / 2;
                    if (!here) continue;
                    float[] spot = spot(pass, across, rowAlong(pass, row));
                    burst(f, "EXPLOSION", spot[0], 0.6f, spot[1], 2, 0.5f);
                    burst(f, "FLAME", spot[0], 0.3f, spot[1], 8, 0.7f);
                }
                float[] middle = spot(pass, 0, rowAlong(pass, row));
                sound(f, "entity.generic.explode", middle[0], middle[1], 3f, dudBlows ? 1.4f : 0.7f + row * 0.08f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
