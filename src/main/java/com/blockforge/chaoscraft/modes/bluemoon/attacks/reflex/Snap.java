package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** What the quick Blue Moon attacks share: a diary of blows to come, each marked before it lands. */
abstract class Snap extends ZoneScript {
    private record Blow(int shown, int from, int to, Hit mark, IntFunction<Hit> zone) {}

    private final List<Blow> blows = new ArrayList<>();

    /** A still zone: marked from {@code shown}, hurting for {@code ticks} from {@code from}. */
    protected final void blow(int shown, int from, int ticks, Hit zone) {
        blows.add(new Blow(shown, from, from + ticks, zone, t -> zone));
        replan();
    }

    /** A moving zone. {@code mark} is what is drawn beforehand, or null for nothing. */
    protected final void sweep(int shown, int from, int ticks, Hit mark, IntFunction<Hit> zone) {
        blows.add(new Blow(shown, from, from + ticks, mark, zone));
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Blow blow : blows) {
            if (t >= blow.from && t < blow.to) hits.add(blow.zone.apply(t));
        }
        return hits;
    }

    /** Aim and pose for this tick. Every bone starts hidden. */
    protected abstract void play(int t, Frame f);

    @Override
    protected final void show(int t, Frame f) {
        for (Bone bone : bones()) f.bone(bone).visible = false;
        play(t, f);
        for (Blow blow : blows) {
            if (blow.mark != null && t >= blow.shown && t < blow.from && (t == blow.shown || t % 4 == 0)) {
                f.warn(blow.mark, warningColour());
            }
        }
    }

    @Override
    protected int warningColour() {
        return MoonKit.FROST;
    }

    /** A time that shrinks as the attack is sped up, but never below {@code floor} ticks. */
    protected final int beat(float base, int floor) {
        return Math.max(floor, Math.round(base / stage.speed()));
    }

    protected final float tx() {
        return stage.target.pos.x;
    }

    protected final float tz() {
        return stage.target.pos.z;
    }

    /** Whether the player is looking within an angle of a spot. */
    protected final boolean watched(float x, float z) {
        return stage.target.looksAt(x, z, HitMath.SEEN_ANGLE);
    }
}
