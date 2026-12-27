package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;

import java.util.ArrayList;
import java.util.List;

/** Zones booked ahead of time, for attacks that aim at where you are: drawn first, then they hurt. */
public final class Threats {
    private record Timed(Hit zone, int from, int until, boolean outlined) {}

    private final List<Timed> list = new ArrayList<>();

    public void add(Hit zone, int from, int ticks) {
        list.add(new Timed(zone, from, from + ticks, true));
    }

    /** Like add, but with no outline on the floor: something that already shows itself. */
    public void addUnmarked(Hit zone, int from, int ticks) {
        list.add(new Timed(zone, from, from + ticks, false));
    }

    public List<Hit> at(int t) {
        List<Hit> out = new ArrayList<>();
        for (Timed timed : list) if (t >= timed.from && t < timed.until) out.add(timed.zone);
        return out;
    }

    public void clear() {
        list.clear();
    }

    /** Adds what hurts on this tick and draws what is about to. */
    public void play(int t, Frame f, int lead, int colour) {
        list.removeIf(timed -> t > timed.until + 1);
        int drawn = 0;
        for (Timed timed : list) {
            if (t >= timed.from && t < timed.until) f.hit(timed.zone);
            else if (timed.outlined && t % 4 == 0 && timed.from > t && timed.from - t <= lead && drawn < 36) {
                f.warn(timed.zone, colour);
                drawn++;
            }
        }
    }
}
