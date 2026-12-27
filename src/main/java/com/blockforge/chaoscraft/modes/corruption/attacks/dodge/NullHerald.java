package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * The herald of the null. It hollows the ground around itself, deletes the floor in a checker and
 * then the other half, lunges three times in a row, and opens an eye that must not be looked at.
 */
public class NullHerald extends Beast {
    private static final int HOLLOW = 0, TILES = 1, LUNGES = 2, EYE = 3;
    private static final float TILE = 2.3f;

    private Bone[] tiles, halo;
    private Bone eye;
    private final Vector3f middle = new Vector3f(), gazeAt = new Vector3f();
    private int tilesAt = -1000, eyeAt = -1000, lungeAt;

    @Override
    public String model() {
        return "fallenwarden2";
    }

    @Override
    protected float modelScale() {
        return 1.3f;
    }

    private int beat() {
        return Math.max(30, stage.warn());
    }

    @Override
    protected Blow[] blows() {
        return new Blow[]{
                new Blow("attack6", 10, 43, 2.5f, ticks(6)),
                new Blow("attack5", 21, 50, 5f, ticks(4)),
                new Blow("attack2", 12, 26, 4f, beat() * 2 + 6),
                new Blow("activate", 30, 36, 6f, ticks(20)),
        };
    }

    @Override
    protected void dress() {
        tiles = new Bone[13];
        for (int i = 0; i < tiles.length; i++) {
            tiles[i] = bone();
            tiles[i].add(Glitch.box("black_concrete", 0, 0, 0, TILE - 0.3f, 0.14f, TILE - 0.3f));
            Glitch.wire(tiles[i], "magenta_concrete", 0, 0.05f, 0, TILE - 0.25f, 0.1f, TILE - 0.25f, 0.1f);
            tiles[i].add(Glitch.box("black_stained_glass", 0, 0.5f, 0, 0.7f, 0.9f, 0.7f).rotY(0.78));
        }
        halo = new Bone[8];
        for (int i = 0; i < halo.length; i++) {
            halo[i] = bone();
            halo[i].add(Glitch.box(i % 2 == 0 ? "crying_obsidian" : "black_concrete", 0, 0, 0, 0.22f, 1.2f, 0.22f));
        }
        eye = bone();
        Glitch.eye(eye, "magenta_concrete", 0.9f);
    }

    /** Tiles of one colour of the checker: parity 0 has 13, parity 1 has 12. */
    private Hit[] checker(int parity) {
        Hit[] hits = new Hit[parity == 0 ? 13 : 12];
        int n = 0;
        for (int i = 0; i < 25; i++) {
            if (i % 2 != parity) continue;
            hits[n++] = new Hit.Rect(middle.x + (i % 5 - 2) * TILE, middle.z + (i / 5 - 2) * TILE, TILE / 2 - 0.3f,
                    TILE / 2 - 0.3f, 0, 0, 3);
        }
        return hits;
    }

    private void lunge(int hit) {
        face(stage.target.pos.x, stage.target.pos.z, 180);
        float far = Math.min(14, stage.target.distanceXZ(pos.x, pos.z) + 4);
        strike(hit, 3, line(0, far, 2f * grow, 0, 3));
        lungeAt = hit;
    }

    @Override
    protected void aim(int kind, int hit, Frame f) {
        switch (kind) {
            case HOLLOW -> {
                float inner = 2.8f * grow;
                strike(hit, 3, new Hit.Sector(pos.x, pos.z, inner, 9.5f, 0, (float) (Math.PI * 2), 0, 3));
                strike(hit + ticks(20), 3, new Hit.Circle(pos.x, pos.z, inner, 0, 3));
                f.sound("block.respawn_anchor.deplete", pos.x, 2, pos.z, 3f, 0.6f);
                f.notice("IN, THEN OUT", Glitch.MAGENTA);
            }
            case TILES -> {
                middle.set(stage.target.pos.x, 0, stage.target.pos.z);
                tilesAt = hit;
                // The shown tiles go first, then the ones between them
                plan(hit, 3, checker(0));
                plan(hit + ticks(20), 3, checker(1));
                f.sound("block.glass.break", middle.x, 1, middle.z, 3f, 0.5f);
            }
            case LUNGES -> {
                lunge(hit);
                f.sound("entity.zombie.villager_converted", pos.x, 2, pos.z, 1.5f, 0.5f);
            }
            default -> {
                eyeAt = hit;
                gazeAt.set(pos);
                plan(hit, 22, new Hit.Stare(pos.x, pos.z, 0, 0, YARD + 3));
                strike(hit + ticks(6), 3, new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.8f * grow, 0, 3));
                f.sound("entity.elder_guardian.curse", pos.x, 3, pos.z, 0.8f, 1.4f);
                f.notice("LOOK AWAY FROM THE EYE", Glitch.RED);
            }
        }
    }

    @Override
    protected void act(int kind, int into, int t, Frame f) {
        switch (kind) {
            case HOLLOW -> {
                if (into == ticks(10) || into == ticks(30)) impact(f, pos.x, pos.z);
            }
            case TILES -> {
                if (into == ticks(21) || into == ticks(41)) impact(f, middle.x, middle.z);
            }
            case LUNGES -> {
                // Twice more, each aimed afresh
                for (int k = 1; k <= 2; k++) {
                    int hit = t - into + ticks(12) + k * beat();
                    if (t == hit - beat() + 4) lunge(hit);
                    if (t == hit - ticks(12)) {
                        play("idle", t);
                        play("attack2", t);
                    }
                }
                if (t == lungeAt) {
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                    for (int d = 2; d < 12; d += 2) Glitch.burst(f, pos.x + sin(yaw) * d, 1, pos.z + cos(yaw) * d, 0.5f);
                }
            }
            default -> {
                if (into == ticks(30)) f.sound("entity.warden.sonic_boom", pos.x, 3, pos.z, 2f, 0.5f);
            }
        }
    }

    @Override
    protected void linger(int t, Frame f) {
        int strike = t - tilesAt;
        int parity = strike < 3 ? 0 : 1;
        for (int i = 0; i < tiles.length; i++) {
            int cell = i * 2 + parity;
            if (tilesAt < 0 || strike < -beat() || strike > ticks(20) + 5 || cell >= 25) {
                f.bone(tiles[i]).hide();
                continue;
            }
            boolean bang = strike >= 0 && strike < 3 || strike >= ticks(20) && strike < ticks(20) + 4;
            Glitch.pose(f, tiles[i]).at(middle.x + (cell % 5 - 2) * TILE, bang ? 0.7f : 0.08f,
                    middle.z + (cell / 5 - 2) * TILE).scale(1, bang ? 4 : 1, 1);
        }
        for (int i = 0; i < halo.length; i++) {
            double a = i * Math.PI / 4 + t * 0.06;
            Glitch.pose(f, halo[i]).at(pos.x + sin(a) * 1.7f, 4.6f * grow + 0.3f * sin(t * 0.1 + i) + lift,
                    pos.z + cos(a) * 1.7f).rotY(a).rotZ(0.3 * sin(t * 0.08));
        }
        int open = t - eyeAt;
        if (eyeAt >= 0 && open > -beat() && open < 26) {
            float size = smooth((open + beat()) / (float) beat()) * (open >= 0 ? 1.6f : 1);
            Glitch.pose(f, eye).at(gazeAt.x, 6, gazeAt.z)
                    .rotY(Math.atan2(stage.target.pos.x - gazeAt.x, stage.target.pos.z - gazeAt.z)).scale(size);
            if (open >= 0 && t % 2 == 0) f.dust(Glitch.MAGENTA, gazeAt.x, 6, gazeAt.z, 14, 2.2f, 2f);
        } else {
            f.bone(eye).hide();
        }
    }
}
