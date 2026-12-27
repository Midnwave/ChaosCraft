package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A spiked ceiling hangs from two winches. It only stops short if someone is standing on the winch
 * plates when it comes down: alone, run to the plate that glows; in company, man both.
 */
public class WinchWatch extends DodgeScript {
    private static final float PLATE_X = 4.2f, PLATE = 1.5f, HIGH = 8;
    private static final int REST = 66;

    private final Bone[] plates = new Bone[2], glows = new Bone[2], spikes = new Bone[2], chains = new Bone[4];
    private Bone ceiling, winches, sweep;
    private int drops, fall;
    private float sweepSpeed;
    private int[] lit;
    private Boolean[] held;

    @Override
    protected void build() {
        drops = Math.round(stage.option("drops"));
        fall = Math.max(40, Math.round(stage.option("drop-ticks") / stage.speed()));
        sweepSpeed = stage.option("chain-speed");
        lit = new int[drops];
        held = new Boolean[drops];
        lit[0] = stage.random.nextInt(2);
        for (int i = 1; i < drops; i++) lit[i] = stage.random.nextInt(3) == 0 ? lit[i - 1] : 1 - lit[i - 1];
        for (int p = 0; p < 2; p++) {
            plates[p] = bone();
            IronWorks.disc(plates[p], "iron_block", PLATE, 0.1f, 0.05f);
            IronWorks.ring(plates[p], "netherite_block", PLATE, 14, 0.24f, 0.16f, 0.08f);
            IronWorks.ring(plates[p], "polished_blackstone", 0.6f, 8, 0.2f, 0.14f, 0.12f);
            glows[p] = bone();
            IronWorks.ring(glows[p], "ochre_froglight", PLATE - 0.3f, 12, 0.24f, 0.14f, 0.16f);
            IronWorks.box(glows[p], "yellow_stained_glass", 0, 2.2f, 0, 0.35f, 4.4f, 0.35f);
            spikes[p] = bone();
            for (int i = 0; i < 7; i++) {
                double a = Math.PI * 2 * i / 6;
                float r = i == 6 ? 0 : 1;
                IronWorks.stake(spikes[p], sin(a) * r, cos(a) * r, 1.8f);
            }
        }
        ceiling = bone();
        for (int s = -1; s <= 1; s += 2) {
            IronWorks.box(ceiling, "polished_blackstone", s * 7.2f, 0.35f, 0, 0.6f, 0.7f, 15);
            IronWorks.box(ceiling, "polished_blackstone", 0, 0.35f, s * 7.2f, 15, 0.7f, 0.6f);
        }
        for (int i = -2; i <= 2; i++) {
            IronWorks.box(ceiling, "iron_block", i * 2.6f, 0.5f, 0, 0.35f, 0.35f, 14.4f);
            IronWorks.box(ceiling, "iron_block", 0, 0.5f, i * 2.6f, 14.4f, 0.35f, 0.35f);
            for (int j = -2; j <= 2; j++) {
                IronWorks.box(ceiling, "netherite_block", i * 2.6f, 0.05f, j * 2.6f, 0.3f, 0.7f, 0.3f).rotY(Math.PI / 4);
                IronWorks.box(ceiling, "iron_block", i * 2.6f, -0.35f, j * 2.6f, 0.12f, 0.4f, 0.12f);
            }
        }
        winches = bone();
        for (int s = -1; s <= 1; s += 2) {
            IronWorks.box(winches, "dark_oak_log", s * 9.2f, 5.5f, 0, 0.8f, 11, 0.8f);
            IronWorks.box(winches, "stripped_dark_oak_log[axis=z]", s * 9.2f, 11.2f, 0, 1.6f, 1.6f, 2.6f);
            IronWorks.ring(winches, "iron_block", 1.2f, 10, 0.22f, 0.3f, 11.2f);
        }
        for (int i = 0; i < 4; i++) {
            chains[i] = bone();
            for (int k = 0; k < 8; k++) {
                IronWorks.box(chains[i], "iron_chain", 0, -(k + 0.5f) / 8, 0, 0.6f, 0.127f, 0.6f);
            }
        }
        sweep = bone();
        for (int k = -7; k <= 7; k++) {
            IronWorks.box(sweep, "iron_chain[axis=x]", k, 0.3f, 0, 1.05f, 0.5f, 0.5f);
        }
        IronWorks.spikedBall(sweep, -7.6f, 0.35f, 0, 0.45f);
        IronWorks.spikedBall(sweep, 7.6f, 0.35f, 0, 0.45f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 6.8f, 6.8f);
    }

    private int startOf(int drop) {
        return stage.warn() + drop * (fall + REST);
    }

    @Override
    public int duration() {
        return startOf(drops) + 6;
    }

    private int dropAt(int t) {
        return Math.max(0, Math.min(drops - 1, (t - stage.warn()) / (fall + REST)));
    }

    private boolean manned(int drop) {
        float x0 = -PLATE_X;
        if (stage.actors.size() < 2) {
            return stage.target.distanceXZ(lit[drop] == 0 ? x0 : PLATE_X, 0) <= PLATE;
        }
        for (Actor first : stage.actors) {
            if (first.distanceXZ(x0, 0) > PLATE) continue;
            for (Actor second : stage.actors) {
                if (second != first && second.distanceXZ(PLATE_X, 0) <= PLATE) return true;
            }
        }
        return false;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / (warn * 0.7f));
        int drop = dropAt(t);
        int since = t - startOf(drop);
        boolean team = stage.actors.size() >= 2;
        if (since == fall) held[drop] = manned(drop);
        boolean stopped = held[drop] != null && held[drop];
        boolean slammed = held[drop] != null && !held[drop];

        float y = HIGH;
        if (since >= 0) {
            float down = clamp01(since / (float) fall);
            y = lerp(HIGH, 3, down * down);
            if (since > fall) y = stopped ? lerp(3, HIGH, smooth((since - fall - 6) / 18f))
                    : lerp(since < fall + 4 ? 1.2f : 0.9f, HIGH, smooth((since - fall - 10) / 20f));
            if (slammed && since >= fall && since < fall + 4) f.hit(new Hit.Rect(0, 0, 8, 8, 0, 0, 3));
        }
        y += 8 * (1 - rise);
        f.bone(ceiling).at(0, y, 0);
        f.bone(winches).at(0, -12 * (1 - rise), 0);
        for (int i = 0; i < 4; i++) {
            int sx = i < 2 ? -1 : 1;
            int sz = i % 2 == 0 ? -1 : 1;
            float dx = sx * 7.2f - sx * 9.2f;
            float dz = sz * 7.2f;
            float dy = y + 0.7f - 11.2f;
            float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            Frame.State chain = f.bone(chains[i]).at(sx * 9.2f, 11.2f - 12 * (1 - rise), 0);
            chain.rot.rotationTo(0, -1, 0, dx / length, dy / length, dz / length);
            chain.scale(1, length, 1);
        }
        for (int p = 0; p < 2; p++) {
            float x = p == 0 ? -PLATE_X : PLATE_X;
            f.bone(plates[p]).at(x, -0.3f * (1 - rise), 0);
            boolean wanted = (team || lit[drop] == p) && since >= -20 && since < fall;
            Frame.State glow = f.bone(glows[p]).at(x, 0, 0);
            if (!wanted) glow.hide();
            // Whoever held it is paid with spikes a moment later
            boolean used = stopped && (team || lit[drop] == p);
            Frame.State teeth = f.bone(spikes[p]);
            if (used && since >= fall + 16 && since < fall + 30) {
                teeth.at(x, -1.9f + 1.9f * smooth((since - fall - 15) / 2f) - 1.9f * smooth((since - fall - 24) / 5f), 0);
            } else {
                teeth.hide();
            }
            if (used && since > fall && since < fall + 16 && since % 4 == 0) {
                f.warn(new Hit.Circle(x, 0, PLATE, 0, 2.5f), 0xFF4030);
                f.particle("CRIT", x, 0.2f, 0, 12, 1);
            }
            if (used && since >= fall + 16 && since < fall + 20) f.hit(new Hit.Circle(x, 0, PLATE, 0, 2.5f));
            if (used && since == fall + 16) f.sound("item.trident.hit_ground", x, 1, 0, 3f, 0.6f);
        }

        // A low chain comes across the floor while the ceiling is winding back up
        int across = since - fall - 24;
        Frame.State low = f.bone(sweep);
        if (held[drop] != null && across >= -10 && across < 36) {
            float z = 8 - sweepSpeed * Math.max(0, across);
            float side = drop % 2 == 0 ? 1 : -1;
            low.at(0, across < 0 ? -1 - across * -0.1f : 0, z * side);
            if (across >= 0) {
                f.hit(new Hit.Lane(-8, z * side, 8, z * side, 0.45f, 0, 0.6f));
                if (across % 6 == 0) f.sound("block.chain.step", 0, 0, z * side, 3f, 0.6f);
            } else if (across % 4 == 0) {
                f.warn(new Hit.Lane(-7, z * side, 7, z * side, 0.6f, 0, 0.6f), 0xFF8800);
            }
        } else {
            low.hide();
        }

        if (since == 0) {
            f.sound("block.chain.break", 0, 8, 0, 3f, 0.5f);
            f.notice(team ? "Man both winch plates!" : "Run to the glowing plate!", 0xFFD060);
        }
        if (since > 0 && since < fall && since % Math.max(3, (fall - since) / 4) == 0) {
            f.sound("block.note_block.hat", 0, 3, 0, 3f, 0.6f + since / (float) fall);
        }
        if (since == fall) {
            if (stopped) {
                f.sound("block.anvil.use", 0, 3, 0, 3f, 0.6f);
                f.sound("block.iron_trapdoor.close", 0, 3, 0, 3f, 0.5f);
            } else {
                f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.5f);
                f.sound("block.anvil.land", 0, 1, 0, 3f, 0.5f);
                f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.3f, 0, 80, 5);
            }
        }
        if (t == 0) f.sound("block.chain.place", 0, 6, 0, 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int drop = dropAt(t);
        int since = t - startOf(drop);
        boolean team = stage.actors.size() >= 2;
        int index = Math.max(0, stage.actors.indexOf(me));
        if (since > fall) {
            float side = drop % 2 == 0 ? 1 : -1;
            float x = (team ? index == 0 : lit[drop] == 0) ? -1.6f : 1.6f;
            Coach coach = Coach.run(x, 0, "Off the plate, then hop the chain");
            int across = since - fall - 24;
            if (me.air <= 0.001f && across >= -2 && across < 36) {
                for (int k = 1; k <= 3; k++) {
                    float z = (8 - sweepSpeed * Math.max(0, across + k)) * side;
                    if (Math.abs(z - me.pos.z) < 0.6f) return coach.andJump();
                }
            }
            return coach;
        }
        int plate = team ? index % 2 : lit[drop];
        return Coach.run(plate == 0 ? -PLATE_X : PLATE_X, 0, "Stand on the winch plate");
    }
}
