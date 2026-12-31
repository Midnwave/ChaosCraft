package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** One move of its claws, a foot or its jaws. Everyone who is where that goes is hit, also those it is not after. */
final class Melee extends GiantAttack {
    /**
     * One of them.
     *
     * @param pose  what it does for that. Where and when that hits is written down with it
     * @param aims  for so many seconds it still turns to them
     * @param death what is said about whoever dies of it, after their name
     * @param fits  where somebody has to be for it
     * @param from  where it comes from when somebody is there: whoever has something firm on the way from there is not hit
     */
    record Kind(String id, Pose pose, double aims, double damage, double often, double pause, String answer, String death, Push push, Predicate<Aim> fits, UnaryOperator<Spot> from) {}

    /** From its side, at the height they are at themselves as far as it gets, and the same close to the ground. */
    private static final UnaryOperator<Spot> SIDE = at -> Strikes.side(at, true), LOW = at -> Strikes.side(at, false);
    /** From above them. Its foot is right over them, and its claws come down in front of it. */
    static final UnaryOperator<Spot> ABOVE = at -> new Spot(at.right() * 0.35, at.up() + 3.2, at.ahead() * 0.35), OVER = at -> new Spot(at.right() * 0.7, at.up() + 4.5, at.ahead() * 0.7);

    static final List<Kind> KINDS = List.of(
            new Kind("claw_sweep", Pose.SWIPE, 0.25, 1600, 3, 0, "Keep a wall between you and its claws. Each sweep tears one down.", "was torn apart by ???",
                    new Push(0.6, 0.9, 0.45), aim -> aim.upright() && aim.free() && aim.wide() && aim.far() >= 2.4 && aim.far() <= 8.6 && isBetween(aim, -2.6, 4.2), SIDE),
            new Kind("stomp", Pose.STOMP, 0.2, 1800, 3, 0, "Get out from under it as soon as it looks down.", "was crushed under the foot of ???",
                    new Push(0.9, 0, 0.5), aim -> aim.upright() && aim.far() <= 3 && isBetween(aim, -2.6, 2.8), ABOVE),
            new Kind("overhead_claw", Pose.SWAT, 0.3, 1500, 3, 0, "It pulls down whoever is above it. A roof over you stops its claws once.", "was pulled down by ???",
                    new Push(0.2, 0, -1.2), aim -> aim.upright() && aim.reaches() && aim.far() <= 6.6 && isBetween(aim, 2.4, 15.2), OVER),
            new Kind("bite", Pose.LUNGE, 0.5, 2200, 1, 8, "It draws itself up and goes still. Step aside right then.", "was bitten in half by ???",
                    new Push(1.1, 0, 0.35), aim -> aim.upright() && aim.grounded() && aim.free() && aim.far() >= 4.4 && aim.far() <= 8.2 && isBetween(aim, -1.5, 3.5), SIDE),
            new Kind("tunnel_claw", Pose.SNATCH, 0.35, 1500, 3, 0, "Its arm shoots along the tunnel. Get around a corner.", "was dragged into the dark by ???",
                    new Push(-0.9, 0, 0.25), aim -> (aim.stance() == Stance.FOURS || aim.stance() == Stance.TUNNEL) && aim.free() && aim.far() <= 12.4 && isBetween(aim, -3, 3.8), LOW),
            new Kind("tunnel_bite", Pose.SNAP, 0.24, 1700, 3, 0, "Flat in a tunnel it can only snap right in front of it. Keep your distance.", "was swallowed by ???",
                    new Push(0.8, 0, 0.2), aim -> aim.stance() == Stance.FLAT && aim.free() && aim.far() <= 6.4 && isBetween(aim, -2.5, 3.5), LOW));

    private final Kind kind;
    /** The number of what it does, and how far into that it was the last time. */
    private int act;
    private double before;

    Melee(BloodNightMode mode, Kind kind) {
        super(mode, kind.id, kind.answer, kind.damage, kind.often, kind.pause);
        this.kind = kind;
    }

    private static boolean isBetween(Aim aim, double low, double high) {
        return aim.up() >= low && aim.up() <= high;
    }

    @Override
    public AbstractAttack newInstance() {
        return new Melee(mode, kind);
    }

    @Override
    boolean fits(Aim aim, Player who) {
        return kind.fits.test(aim);
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().act(kind.pose, null);
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        if (now < 0) {
            finish();
            return;
        }
        Player prey = prey();
        if (now < kind.aims && prey != null) giant().face(prey.getEyeLocation());
        lands(kind.pose, before, now, kind.pose == Pose.SWIPE, kind.from, kind.death, kind.push);
        before = now;
    }
}
