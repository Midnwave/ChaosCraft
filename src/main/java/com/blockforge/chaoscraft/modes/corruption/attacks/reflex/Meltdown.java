package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A void reactor boots beside you, and leaving its ring early is what kills. Wait, hold your nerve, and
 * run only when the rods drop and it flashes white. An amber sputter is nothing.
 */
public class Meltdown extends Quick {
    private int rounds, escape;
    private int[] shown, sealed, scram, sputter;
    private float ring, blast;
    private final float[][] core = new float[10][];
    private Bone body, rods, hold, amber, white, fireball;
    private Bone[] cage;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("meltdowns"));
        escape = Math.max(17, ticks(stage.option("escape-ticks")));
        boolean fakes = stage.option("fakes") >= 1;
        ring = 2.6f * stage.size();
        blast = 3.6f * stage.size();
        shown = new int[rounds];
        sealed = new int[rounds];
        scram = new int[rounds];
        sputter = new int[rounds];
        int at = 2;
        for (int i = 0; i < rounds; i++) {
            shown[i] = at;
            sealed[i] = Math.max(stage.warn(), at + notice());
            scram[i] = sealed[i] + Math.max(24, ticks(28 + stage.random.nextInt(28)));
            sputter[i] = fakes ? sealed[i] + (scram[i] - sealed[i]) / 2 - 4 : -100;
            at = scram[i] + escape + 8;
        }
        body = bone();
        for (int i = 0; i < 8; i++) {
            float a = TAU * i / 8;
            body.add(box("polished_blackstone", sin(a) * 0.65f, 0.3f, cos(a) * 0.65f, 0.55f, 0.6f, 0.3f).rotY(a));
            if (i % 2 == 0) body.add(box("iron_bars", sin(a) * 0.6f, 1.5f, cos(a) * 0.6f, 0.5f, 1.8f, 0.1f).rotY(a));
        }
        body.add(box("chiseled_deepslate", 0, 2.6f, 0, 1.3f, 0.4f, 1.3f));
        body.add(box("lightning_rod", 0, 3.2f, 0, 1f, 1f, 1f));
        hold = glow("verdant_froglight", 0.6f);
        amber = glow("ochre_froglight", 0.68f);
        white = glow("sea_lantern", 0.8f);
        rods = make();
        cage = makeMany(12, box("iron_block", 0, 0.7f, 0, 0.16f, 1.4f, 0.16f),
                box("lime_stained_glass", 0, 1.5f, 0, 0.24f, 0.24f, 0.24f),
                box("lime_stained_glass", 0, 0.05f, 0, 1.1f, 0.06f, 0.14f));
        fireball = bone();
        for (Part part : Shapes.sphere("magenta_stained_glass", 1, 60)) fireball.add(part.ghost());
        yard(Fence.circle(0, 0, 6 + blast));
    }

    private Bone glow(String block, float width) {
        return make(box(block, 0, 1.5f, 0, width, 1.8f, width).rotY(0.78),
                box(block, 0, 1.5f, 0, width * 0.7f, 2.0f, width * 0.7f));
    }

    @Override
    public int duration() {
        return scram[rounds - 1] + escape + 18;
    }

    private int now(int t) {
        for (int i = 0; i < rounds; i++) if (t < scram[i] + escape + 5) return i;
        return -1;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < rounds; i++) {
            if (t != shown[i]) continue;
            float[] p = off(px(), pz(), stage.random.nextFloat() * TAU, 1.5f);
            float far = (float) Math.hypot(p[0], p[1]);
            if (far > 4) {
                p[0] *= 4 / far;
                p[1] *= 4 / far;
            }
            core[i] = p;
            for (int k = sealed[i]; k < scram[i]; k++) plan(k, 1, Hit.outside(p[0], p[1], ring, 0, FULL));
            plan(scram[i] + escape, 5, new Hit.Circle(p[0], p[1], blast, 0, FULL));
            f.sound("block.beacon.activate", p[0], 1, p[1], 2.5f, 0.6f);
        }
        for (Bone bone : new Bone[]{body, rods, hold, amber, white, fireball}) f.bone(bone).hide();
        hide(f, cage);
        int i = now(t);
        if (i < 0 || core[i] == null) return;
        float x = core[i][0], z = core[i][1];
        int boom = scram[i] + escape;
        if (t >= boom) {
            pose(f, fireball).at(x, 1, z).scale(blast * smooth((t - boom + 1) / 3f));
        }
        float pop = smooth((t - shown[i]) / 8f);
        pose(f, body).at(x, -3 * (1 - pop), z);
        boolean flicker = t >= sputter[i] && t < sputter[i] + 9;
        boolean running = t >= scram[i] && t < boom;
        float shake = running ? sin(t * 3.1f) * 0.07f : flicker ? sin(t * 2.4f) * 0.04f : 0;
        if (t < boom) pose(f, running ? white : flicker ? amber : hold).at(x + shake, 0, z);
        if (t >= sealed[i] - 6 && t < scram[i] + 4) {
            float down = t < scram[i] ? smooth((t - sealed[i] + 6) / 6f) : 1 - smooth((t - scram[i]) / 4f);
            circle(f, cage, x, z, ring + 0.15f, -1.6f * (1 - down));
        }
        if (t == sealed[i] - 6) {
            f.sound("block.iron_door.close", x, 1, z, 2.5f, 0.6f);
            f.notice("STAY CLOSE", 0x40FF90);
        }
        if (t >= sealed[i] && t < scram[i] && t % 10 == 0) f.sound("block.note_block.bass", x, 2, z, 2f, 0.8f);
        if (t == sputter[i]) {
            f.sound("block.sculk_sensor.clicking", x, 2, z, 2.5f, 0.6f);
            f.particle("LARGE_SMOKE", x, 2.8f, z, 8, 0.4f);
        }
        if (t == scram[i]) {
            f.sound("block.beacon.deactivate", x, 2, z, 3f, 1.8f);
            f.sound("block.note_block.pling", x, 2, z, 3f, 2f);
            f.notice("SCRAM - RUN", 0xFFFFFF);
        }
        if (running && t % 3 == 0) {
            f.particle("END_ROD", x, 2.4f, z, 8, 0.6f);
            f.sound("block.note_block.hat", x, 2, z, 2f, 1.9f);
        }
        if (t == boom) {
            f.sound("entity.generic.explode", x, 1, z, 2.5f, 0.6f);
            f.sound("entity.warden.sonic_boom", x, 1, z, 1.5f, 0.8f);
            f.particle("EXPLOSION", x, 1.2f, z, 8, blast * 0.45f);
            f.particle("REVERSE_PORTAL", x, 1.5f, z, 80, blast * 0.6f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = now(t);
        if (i < 0 || core[i] == null) return Coach.NONE;
        float x = core[i][0], z = core[i][1];
        float way = towards(x, z, me.pos.x, me.pos.z);
        if (t < scram[i]) {
            if (dist(me.pos.x, me.pos.z, x, z) < 1.5f) return new Coach(null, null, false, false, false, "Wait...");
            float[] to = off(x, z, way, 1.2f);
            return Coach.run(to[0], to[1], "Get close!");
        }
        float[] to = off(x, z, way, blast + 0.9f);
        return Coach.run(to[0], to[1], "Run!");
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
