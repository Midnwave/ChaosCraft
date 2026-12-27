package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A black sun rises in front of you. When its eye opens you must not be looking, and while your back
 * is turned it burns a line across the ground through where you stand.
 */
public class BlackSun extends DoomZones {
    private static final float OUT = 14;
    private static final float HIGH = 8;

    private Bone orb, lids, lower, eye, corona, ray;
    private Bone[] shards;
    private float[][] places;
    private float[][] rays;

    @Override
    protected void build() {
        int flares = Math.round(stage.option("flares"));
        places = new float[flares][];
        rays = new float[flares][];
        float s = stage.size() * width() / 1.7f;
        orb = bone();
        Kit.ball(orb, "black_concrete", 2.6f, 0);
        corona = bone();
        for (int i = 0; i < 16; i++) {
            double a = Kit.TAU * i / 16;
            float r = i % 2 == 0 ? 4.0f : 3.4f;
            corona.add(Kit.block(i % 2 == 0 ? "red_stained_glass" : "crying_obsidian", sin(a) * r, cos(a) * r, -0.3f,
                    0.4f, i % 2 == 0 ? 2.2f : 1.1f, 0.2f).rotZ(-a));
        }
        eye = bone();
        eye.add(Kit.block("redstone_block", 0, 0, 0, 2.4f, 1.3f, 0.3f));
        eye.add(Kit.block("shroomlight", 0, 0, 0.12f, 1.1f, 1.1f, 0.2f).rotZ(Math.PI / 4).glow(0xFF2200));
        eye.add(Kit.block("black_concrete", 0, 0, 0.26f, 0.3f, 1.2f, 0.1f));
        lids = bone();
        lids.add(Kit.block("netherite_block", 0, 0.5f, 0, 2.9f, 1.0f, 0.5f));
        lower = bone();
        lower.add(Kit.block("netherite_block", 0, -0.5f, 0, 2.9f, 1.0f, 0.5f));
        ray = bone();
        for (int i = 0; i < 14; i++) {
            float z = -13 + i * 2;
            ray.add(Kit.block("black_stained_glass", 0, 1.3f, z, 1.2f * s, 2.6f, 2));
            ray.add(Kit.block("crying_obsidian", i % 2 == 0 ? 0.25f : -0.25f, 0.5f + i % 3 * 0.6f, z, 0.35f, 0.35f, 0.9f).rotZ(i));
            ray.add(Kit.block("red_stained_glass", 0, 0.06f, z, 1.6f * s, 0.1f, 2));
        }
        shards = new Bone[8];
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            shards[i].add(Kit.block("obsidian", 0, 0, 0, 0.5f, 1.6f, 0.5f).rotZ(0.4));
            shards[i].add(Kit.block("crying_obsidian", 0.3f, 0.4f, 0, 0.3f, 0.8f, 0.3f).rotZ(-0.5));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private float width() {
        return stage.option("ray-width");
    }

    private int rises(int i) {
        return Math.max(1, stage.warn() - ticks(20)) + i * ticks(46);
    }

    private int opens(int i) {
        return rises(i) + ticks(24);
    }

    private int burns(int i) {
        return opens(i) + ticks(14);
    }

    @Override
    public int duration() {
        return burns(places.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < places.length; i++) {
            if (places[i] == null) continue;
            if (t >= opens(i) && t < opens(i) + 6) hits.add(new Hit.Stare(places[i][0], places[i][1], 0, 0, 40));
            if (rays[i] != null && t >= burns(i) && t < burns(i) + 4) {
                hits.add(Kit.lane(rays[i][0], rays[i][1], rays[i][2], -13, 13, width() * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xAA22FF;
    }

    @Override
    protected void draw(int t, Frame f) {
        Actor who = stage.target;
        for (int i = 0; i < places.length; i++) {
            if (t == rises(i)) {
                double a = Math.atan2(who.facing.x, who.facing.z) + (stage.random.nextDouble() - 0.5) * 1.1;
                places[i] = new float[]{who.pos.x + sin(a) * OUT, who.pos.z + cos(a) * OUT};
                replan();
                sound(f, "entity.warden.heartbeat", who.pos.x, who.pos.z, 3f, 0.6f);
                sound(f, "block.beacon.deactivate", places[i][0], places[i][1], 4f, 0.5f);
                if (i == 0) f.notice("When the eye opens, look away", 0xCC66FF);
            }
            // The ray is aimed as the eye opens, through where you are standing
            if (t == opens(i) && places[i] != null) {
                float x = who.pos.x, z = who.pos.z;
                rays[i] = new float[]{x, z, Kit.angle(x - places[i][0], z - places[i][1])};
                replan();
                sound(f, "entity.elder_guardian.curse", x, z, 1.5f, 0.6f);
            }
        }
        int now = 0;
        while (now < places.length - 1 && t >= rises(now + 1)) now++;
        float x = 0, z = OUT;
        if (places[now] != null) {
            float fromX = now > 0 && places[now - 1] != null ? places[now - 1][0] : places[now][0];
            float fromZ = now > 0 && places[now - 1] != null ? places[now - 1][1] : places[now][1];
            float u = smooth((t - rises(now)) / 8f);
            x = lerp(fromX, places[now][0], u);
            z = lerp(fromZ, places[now][1], u);
        }
        float y = HIGH - (1 - smooth(t / 16f)) * 10 + sin(t * 0.05) * 0.3f;
        float face = Kit.angle(who.pos.x - x, who.pos.z - z);
        float open = smooth((t - opens(now) + 8) / 8f) * (1 - smooth((t - opens(now) - 8) / 6f));
        if (places[now] == null) open = 0;
        put(f, orb, x, y, z).rotY(t * 0.02);
        put(f, corona, x, y, z).rotY(face).rotZ(t * (open > 0 ? 0.14 : 0.02)).scale(1 + open * 0.3f);
        float fx = x + sin(face) * 2.8f, fz = z + cos(face) * 2.8f;
        put(f, eye, fx, y, fz).rotY(face).scale(1, Math.max(0.05f, open), 1);
        put(f, lids, fx + sin(face) * 0.2f, y + open * 0.75f, fz + cos(face) * 0.2f).rotY(face);
        put(f, lower, fx + sin(face) * 0.2f, y - open * 0.75f, fz + cos(face) * 0.2f).rotY(face);
        if (places[now] != null) {
            int until = opens(now) - t;
            if (until > 0 && until <= 16 && until % 4 == 0) {
                sound(f, "block.note_block.basedrum", who.pos.x, who.pos.z, 3f, 1.6f - until * 0.05f);
                dust(f, 0xFF0000, fx, y, fz, 14, 1f, 3f);
            }
            if (t == opens(now)) {
                sound(f, "entity.wither.ambient", x, z, 4f, 0.5f);
                burst(f, "FLASH", fx, y, fz, 1, 0);
            }
            if (t >= opens(now) && t < opens(now) + 6) burst(f, "REVERSE_PORTAL", fx, y, fz, 40, 1.5f);
        }

        Frame.State beam = put(f, ray, 0, 0, 0);
        beam.hide();
        for (int i = 0; i < places.length; i++) {
            if (rays[i] == null) continue;
            if (t >= burns(i) && t < burns(i) + 6) {
                beam.visible = true;
                beam.pos.set(rays[i][0], ground, rays[i][1]);
                beam.rotY(rays[i][2]).scale(1, 1 - smooth((t - burns(i) - 3) / 3f) * 0.9f, 1);
            }
            if (t == burns(i)) {
                sound(f, "entity.blaze.death", rays[i][0], rays[i][1], 3f, 0.4f);
                sound(f, "item.trident.thunder", rays[i][0], rays[i][1], 2f, 0.7f);
                for (float d = -12; d <= 12; d += 1.5f) {
                    burst(f, "SMOKE", rays[i][0] + sin(rays[i][2]) * d, 1, rays[i][1] + cos(rays[i][2]) * d, 8, 0.4f);
                }
            } else if (t > opens(i) && t < burns(i) && t % 3 == 0) {
                for (float d = -12; d <= 12; d += 1.2f) {
                    dust(f, 0x9922FF, rays[i][0] + sin(rays[i][2]) * d, 0.2f, rays[i][1] + cos(rays[i][2]) * d, 1, 0.1f, 1.8f);
                }
            }
        }
        for (int i = 0; i < shards.length; i++) {
            double a = t * 0.025 + Kit.TAU * i / shards.length;
            put(f, shards[i], x + sin(a) * 5.5f * cos(face), y + sin(a * 2 + i) * 1.2f + cos(a) * 4,
                    z - sin(a) * 5.5f * sin(face)).rotY(face).rotZ(t * 0.05 + i);
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
