package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.modes.bloodnight.Giant.Spot;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** Both fists come down in front of it. They go right through a thin roof, and hit whoever is under it. */
final class GroundSlam extends GiantAttack {
    private static final String ROOF = "breaks-roofs-blocks";
    /** For so many seconds it still turns to them. */
    private static final double AIMS = 1.2;
    /** How far away from it somebody can be, and how far above its feet, in blocks at its usual size. And how far below them, in blocks however big it is. */
    private static final double FROM = 2.4, TO = 8.6, HIGH = 3, DEEP = 9.5;
    /** Its fists come from so high above its feet: what is over somebody's head up to there is their roof. It breaks so far around them. */
    private static final int FISTS = 10, AROUND = 2;
    /** How big the hole is that they leave in the ground, in blocks around the middle and in blocks of stone. */
    private static final double HOLE = 1.8;
    private static final int GROUND = 20 * Toughness.STONE;
    private static final Push PUSH = new Push(0.8, 0, 0.5);

    private int act;
    private double before;
    private boolean broke;

    GroundSlam(BloodNightMode mode) {
        super(mode, "ground_slam", "Its fists go through a thin roof. Have more blocks over your head.", 2000, 2, 6);
        config.defineOption(ROOF, 3, 0, 20, "Goes through roofs that are so thick (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new GroundSlam(mode);
    }

    @Override
    boolean fits(Aim aim, Player who) {
        if (!aim.upright() || !aim.grounded() || aim.far() < FROM || aim.far() > TO || aim.up() * giant().size() < -DEEP || aim.up() > HIGH || !mode.config().on(BloodSetting.BREAKS)) return false;
        int roof = roof(who);
        return roof > 0 && roof <= get(ROOF);
    }

    /** How many blocks between somebody's head and its fists stop those. */
    private int roof(Player who) {
        Location at = who.getLocation();
        int roof = 0;
        for (int y = at.getBlockY() + 2; y <= top(); y++) if (giant().isWall(at.getBlockX(), y, at.getBlockZ())) roof++;
        return roof;
    }

    private int top() {
        return (int) Math.floor(giant().at().getY() + FISTS * giant().size());
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        act = giant().act(Pose.SLAM, null);
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        if (now < 0) {
            finish();
            return;
        }
        Player prey = prey();
        if (now < AIMS && prey != null) giant().face(prey.getEyeLocation());
        for (Blow blow : giant().move(Pose.SLAM).blows()) if (now >= blow.from() && before <= blow.to()) comeDown(blow, now);
        before = now;
    }

    private void comeDown(Blow blow, double now) {
        if (!broke) {
            broke = true;
            for (Player who : all()) if (isUnder(blow, now, who) && roof(who) <= get(ROOF)) open(who);
            Location middle = giant().place(0, 0, (FROM + TO) / 2);
            giant().rip(middle.getX(), middle.getY(), middle.getZ(), HOLE, GROUND);
        }
        for (Player who : all()) if (isUnder(blow, now, who) && roof(who) == 0) hit(who, 1, "was buried under the fists of ???", PUSH.of(giant(), who));
    }

    /** Would its fists hit them if nothing was in between? */
    private boolean isUnder(Blow blow, double now, Player who) {
        Spot at = giant().spot(who.getLocation());
        return at.up() * giant().size() >= -DEEP && blow.hits(before, now, at.right(), Math.max(at.up(), blow.low()), at.ahead(), WIDE / giant().size(), who.getHeight() / giant().size());
    }

    /** Takes away what is over somebody's head. */
    private void open(Player who) {
        Location at = who.getLocation();
        for (int dx = -AROUND; dx <= AROUND; dx++) {
            for (int dz = -AROUND; dz <= AROUND; dz++) {
                int x = at.getBlockX() + dx, z = at.getBlockZ() + dz, left = (int) get(ROOF);
                if (dx * dx + dz * dz > AROUND * AROUND) continue;
                for (int y = top(); y >= at.getBlockY() + 2 && left > 0; y--) {
                    if (!giant().isWall(x, y, z)) continue;
                    giant().tear(x, y, z);
                    left--;
                }
            }
        }
    }
}
