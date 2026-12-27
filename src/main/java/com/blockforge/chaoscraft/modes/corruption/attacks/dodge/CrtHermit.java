package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A crab living in a dead monitor. It slams its big claw, sweeps low and then backhands high, and degausses:
 * it drags you in, bursts, and the picture collapses inward. Its job: it spits disks out of its screen. Punch
 * the green ones back at it and leave the red ones alone, they are viruses.
 * Times match the cc_co_crt_hermit model's animations.
 */
public class CrtHermit extends Strain {
    private static final int MARKS = 3;
    private static final float LAND = 1.4f, REACH = 0.8f;

    private static final class Disk {
        private final String id;
        private final boolean good;
        private final int start, land;
        private final Vector3f from, to, turned = new Vector3f();
        private final Hit hit;
        /** The tick it was punched; -1 while it still flies at you. */
        private int back = -1;
        private boolean gone;
        private Actor by;

        private Disk(String id, boolean good, int start, int land, Vector3f from, Vector3f to) {
            this.id = id;
            this.good = good;
            this.start = start;
            this.land = land;
            this.from = from;
            this.to = to;
            this.hit = new Hit.Circle(to.x, to.z, LAND, 0, FULL);
        }
    }

    private final Bone[] green = new Bone[MARKS], red = new Bone[MARKS];
    private final List<Disk> disks = new ArrayList<>();
    private int returned, thrown, nextThrow, nextPulse;
    private boolean lastBad;
    private Actor bitten;

    @Override
    public String model() {
        return "cc_co_crt_hermit";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("claw", 1.2f, 2.8f), new Move("sweep", 1.2f, 3.0f),
                new Move("degauss", 1.5f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Punch the green disks back at it. Leave the red ones!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return act.kind.equals("job") ? super.spot(act) : beside(3.6f);
    }

    @Override
    protected void dress() {
        for (int i = 0; i < MARKS; i++) {
            green[i] = bone();
            Glitch.wire(green[i], "lime_concrete", 0, 0, 0, 1, 1, 1, 0.07f);
            red[i] = bone();
            Glitch.wire(red[i], "red_concrete", 0, 0, 0, 1, 1, 1, 0.07f);
        }
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        float far = (float) Math.hypot(act.aim.x - here.x, act.aim.z - here.z);
        switch (act.kind) {
            case "claw" -> {
                // It scuttles in until the big claw reaches the spot
                act.at.set(inside(ahead(here, act.yaw, Math.max(0, far - 3.2f)), 10));
                strike(act, 1.2f, 1.35f, circle(act.aim, 2.4f * size));
                roll(act, 1.35f, act.aim.x, act.aim.z, 2.6f * size, 10, 9);
            }
            case "sweep" -> {
                act.at.set(inside(ahead(here, act.yaw, Math.max(0, far - 3.5f)), 10));
                strike(act, 1.2f, 1.35f, wedge(act.at, act.yaw, 2.0f, 0, 6 * size, 0, LOW));
                later(act, 2.0f, 2.15f, 1.35f, wedge(act.at, act.yaw, 2.0f, 0, 6 * size, HEAD, TOP));
            }
            case "degauss" -> {
                strike(act, 1.5f, 1.65f, circle(here, 4.2f * size));
                roll(act, 2.4f, here.x, here.z, 9, 1, 9);
            }
            default -> {
            }
        }
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "claw" -> {
                scuttle(act, u);
                if (moment(act, t, 0.4f)) f.sound("block.piston.extend", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 2f, 0.6f);
                    f.sound("entity.generic.explode", act.aim.x, 0, act.aim.z, 1.5f, 1.3f);
                    f.particle("EXPLOSION", act.aim.x, 0.4f, act.aim.z, 3, 0.8f);
                    Glitch.burst(f, act.aim.x, 0.5f, act.aim.z, 1.4f);
                }
            }
            case "sweep" -> {
                scuttle(act, u);
                if (moment(act, t, 0.5f)) f.sound("block.piston.contract", pos.x, 1, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) swish(f, act.yaw, 0.3f, 0.6f);
                if (moment(act, t, 2.0f)) swish(f, act.yaw, 2.1f, 1.0f);
            }
            case "degauss" -> {
                if (moment(act, t, 0.3f)) {
                    f.notice("It's degaussing: pull away!", 0xC060FF);
                    f.sound("block.conduit.activate", pos.x, 2, pos.z, 3f, 0.6f);
                }
                if (u >= 0.8f && u < 1.4f) {
                    drag(f);
                    float radius = lerp(8, 3, (u - 0.8f) / 0.6f);
                    for (int i = 0; i < 10; i++) {
                        double a = t * 0.5 + Math.PI * 2 * i / 10;
                        f.particle("REVERSE_PORTAL", pos.x + sin(a) * radius, 0.6f, pos.z + cos(a) * radius, 4, 0.3f);
                    }
                }
                if (moment(act, t, 1.5f)) {
                    f.sound("entity.generic.explode", pos.x, 1, pos.z, 2f, 1.4f);
                    f.sound("block.respawn_anchor.deplete", pos.x, 1, pos.z, 3f, 0.6f);
                    puff(f, "ELECTRIC_SPARK", pos.x, pos.z, 4.2f * size, 20);
                }
                if (moment(act, t, 2.4f)) {
                    f.particle("FLASH", pos.x, 2.6f, pos.z, 1, 0);
                    f.sound("block.beacon.deactivate", pos.x, 2, pos.z, 3f, 1.8f);
                }
            }
            default -> {
            }
        }
    }

    private void scuttle(Act act, float u) {
        if (u < 0.5f || u > 1.4f) return;
        pos.set(act.origin).lerp(act.at, smooth(clamp01((u - 0.5f) / 0.55f)));
    }

    private void swish(Frame f, float facing, float height, float pitch) {
        f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, pitch);
        for (float a = -1.8f; a <= 1.8f; a += 0.45f) {
            Vector3f p = ahead(pos, facing + a, 3.8f);
            f.particle("SWEEP_ATTACK", p.x, height, p.z, 1, 0.2f);
        }
    }

    /** The degauss coil pulling everyone near it in. */
    private void drag(Frame f) {
        for (Actor actor : stage.actors) {
            float dx = pos.x - actor.pos.x, dz = pos.z - actor.pos.z;
            float far = (float) Math.hypot(dx, dz);
            if (far < 1.5f || far > 9) continue;
            f.push(actor.pos.x, actor.pos.z, 0.2f, dx / far * 0.09f, 0, dz / far * 0.09f);
        }
    }

    // ---- the disks ----

    @Override
    protected void begin(Act act, Frame f) {
        disks.clear();
        returned = 0;
        // The first one is always a green one
        lastBad = true;
        bitten = null;
        nextThrow = now + ticks(1.0f);
        nextPulse = now + ticks(4.0f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (bitten != null) {
            infect(f, bitten);
            f.notice("That one was a virus!", 0xFF4040);
            f.sound("entity.silverfish.hurt", bitten.pos.x, 1, bitten.pos.z, 3f, 0.6f);
            bitten = null;
        }
        if (t >= nextPulse && t + lead() + 24 < failAt(act)) {
            roll(t + lead(), pos.x, pos.z, 1.5f, 12, 8);
            nextPulse = t + ticks(5.0f);
        }
        int flight = Math.max(lead() + 4, ticks(2.2f));
        int flying = 0;
        for (Disk disk : disks) {
            if (!disk.gone && disk.back < 0) flying++;
        }
        if (t >= nextThrow && flying < 2 && t + flight + 10 < failAt(act)) {
            launch(t, flight, f);
            nextThrow = t + ticks(1.5f);
        }
        for (Disk disk : disks) {
            if (disk.gone) continue;
            if (disk.back >= 0) {
                if (t == disk.back + 1) {
                    f.sound("entity.player.attack.strong", disk.turned.x, 1, disk.turned.z, 2f, 1.3f);
                }
                if (t >= disk.back + ticks(0.6f)) {
                    disk.gone = true;
                    returned++;
                    stage.release(disk.by);
                    f.notice("Sent back! " + returned + " / " + wanted(), 0x60FF80);
                    f.sound("block.glass.break", pos.x, 2.5f, pos.z, 3f, 0.8f);
                    f.particle("ELECTRIC_SPARK", pos.x, 2.5f, pos.z, 40, 1.2f);
                }
            } else if (t >= disk.land + 2) {
                disk.gone = true;
                f.particle("CRIT", disk.to.x, 0.6f, disk.to.z, 14, 0.8f);
                f.sound("block.note_block.bit", disk.to.x, 0, disk.to.z, 2f, 0.6f);
            }
        }
    }

    private void launch(int t, int flight, Frame f) {
        Actor who = stage.actors.get(thrown % stage.actors.size());
        float way = heading(pos, who.pos) + (stage.random.nextFloat() - 0.5f) * 0.5f;
        float far = (float) Math.hypot(who.pos.x - pos.x, who.pos.z - pos.z);
        Vector3f to = inside(ahead(pos, way, Math.max(4, Math.min(7.5f, far))), 10);
        Vector3f from = ahead(pos, yaw, 0.9f * size);
        from.y = 2.5f * size;
        boolean bad = !lastBad && stage.random.nextFloat() < 0.45f;
        lastBad = bad;
        Disk disk = new Disk("disk" + thrown++, !bad, t, t + flight, from, to);
        disks.add(disk);
        plan(disk.land, 2, disk.hit);
        mark(t, disk.land + 2, disk.hit);
        f.sound("block.dispenser.launch", from.x, from.y, from.z, 2f, 0.8f);
        f.sound(bad ? "block.note_block.didgeridoo" : "block.note_block.chime", from.x, from.y, from.z, 3f, 1f);
        f.particle("ELECTRIC_SPARK", from.x, from.y, from.z, 16, 0.5f);
    }

    private Vector3f place(Disk disk, int t) {
        if (disk.back >= 0) {
            float k = clamp01((t - disk.back) / (float) ticks(0.6f));
            Vector3f mouth = new Vector3f(pos.x, 2.5f * size, pos.z);
            return new Vector3f(disk.turned).lerp(mouth, k);
        }
        float k = clamp01((t - disk.start) / (float) (disk.land - disk.start));
        Vector3f at = new Vector3f(disk.from).lerp(disk.to, k);
        at.y = lerp(disk.from.y, 0.9f, k) + sin(k * Math.PI) * 1.3f;
        return at;
    }

    @Override
    protected void struck(String id, Actor by) {
        for (Disk disk : disks) {
            if (disk.gone || disk.back >= 0 || !disk.id.equals(id)) continue;
            cancel(disk.hit);
            if (disk.good) {
                disk.turned.set(place(disk, now));
                disk.back = now;
                disk.by = by;
            } else {
                disk.gone = true;
                bitten = by;
            }
        }
    }

    private int wanted() {
        return Math.round(stage.option("disks"));
    }

    @Override
    protected boolean done() {
        return returned >= wanted();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Disk next = null;
        for (Disk disk : disks) {
            if (!disk.gone && disk.back < 0 && disk.good && (next == null || disk.land < next.land)) next = disk;
        }
        if (next == null) return Coach.NONE;
        // Wait just past where it will land, and hit it as it comes in
        Vector3f past = new Vector3f(next.to.x - pos.x, 0, next.to.z - pos.z).normalize(LAND + 0.9f);
        Vector3f stand = inside(past.add(next.to), 10.8f);
        Coach go = Coach.run(stand.x, stand.z, "Punch the green disk back");
        Vector3f at = place(next, t);
        if (t >= next.start + 4 && me.distanceXZ(at.x, at.z) <= 3.5f + REACH - 0.4f) go = go.striking(next.id);
        return go;
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        int fine = 0, foul = 0;
        if (job) {
            for (Disk disk : disks) {
                if (disk.gone) continue;
                Vector3f at = place(disk, t);
                f.prop(disk.id, disk.good ? "item:music_disc_cat" : "item:music_disc_chirp", at.x, at.y, at.z,
                        t * 0.4f, 1.6f);
                if (disk.good && fine < MARKS) {
                    Glitch.pose(f, green[fine++]).at(at.x, at.y, at.z).rotY(t * 0.2);
                } else if (!disk.good && foul < MARKS) {
                    Glitch.pose(f, red[foul++]).at(at.x, at.y, at.z).rotY(-t * 0.3);
                }
                if (disk.back < 0) f.target(disk.id, at.x, at.y, at.z, REACH);
                else f.particle("ELECTRIC_SPARK", at.x, at.y, at.z, 4, 0.2f);
            }
        }
        for (int i = fine; i < MARKS; i++) f.bone(green[i]).hide();
        for (int i = foul; i < MARKS; i++) f.bone(red[i]).hide();
    }
}
