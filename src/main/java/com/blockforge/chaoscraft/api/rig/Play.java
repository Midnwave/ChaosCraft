package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;

/** Runs a script tick by tick and reports who is being touched. Shared by the game, tests and preview. */
public final class Play {
    private final DodgeScript script;
    private final List<HitMath.Box> previous = new ArrayList<>();
    private final List<HitMath.Box> now = new ArrayList<>();
    private List<Hit> previousHits = List.of();
    private final Map<UUID, Integer> immune = new HashMap<>();
    private final int immunityTicks;
    private BiPredicate<Vector3f, Actor> worldCover = (eye, actor) -> false;
    /** Nothing hurts before this tick. */
    private int harmlessUntil;

    /** Gives everyone a moment to read an attack that has just come up in front of them. */
    public void spare(int untilTick) {
        harmlessUntil = Math.max(harmlessUntil, untilTick);
    }

    /** Lets real terrain count as cover against gazes, on top of the structure's own blocks. */
    public void worldCover(BiPredicate<Vector3f, Actor> cover) {
        this.worldCover = cover;
    }

    public Play(DodgeScript script, int immunityTicks) {
        this.script = script;
        this.immunityTicks = immunityTicks;
        for (Bone bone : script.bones()) {
            for (int i = 0; i < bone.parts.size(); i++) {
                previous.add(new HitMath.Box());
                now.add(new HitMath.Box());
            }
        }
    }

    public record Step(Frame frame, List<HitMath.Box> boxes, List<Actor> touched) {}

    public Step step(int tick, List<Actor> actors) {
        Frame frame = script.frame(tick);

        List<HitMath.Box> cover = new ArrayList<>();
        int i = 0;
        for (Bone bone : script.bones()) {
            Frame.State state = frame.bone(bone);
            boolean givesCover = script.givesCover(bone);
            for (Part part : bone.parts) {
                now.get(i).set(state, part);
                if (givesCover) cover.add(now.get(i));
                i++;
            }
        }

        Hit[] earlier = HitMath.pair(frame.hits, previousHits);
        List<Actor> touched = new ArrayList<>();
        for (Actor actor : tick < harmlessUntil ? List.<Actor>of() : actors) {
            Integer until = immune.get(actor.id);
            if (until != null && tick < until) continue;
            if (touches(frame, earlier, actor, cover)) {
                touched.add(actor);
                immune.put(actor.id, tick + immunityTicks);
            }
        }

        for (int b = 0; b < now.size(); b++) previous.get(b).set(now.get(b));
        previousHits = frame.hits;
        return new Step(frame, now, touched);
    }

    private boolean touches(Frame frame, Hit[] earlier, Actor actor, List<HitMath.Box> cover) {
        int i = 0;
        for (Bone bone : script.bones()) {
            Frame.State state = frame.bone(bone);
            for (Part part : bone.parts) {
                if (state.danger && state.visible && part.solid && now.get(i).present
                        && HitMath.touches(previous.get(i), now.get(i), actor)) {
                    return true;
                }
                i++;
            }
        }
        for (int h = 0; h < frame.hits.size(); h++) {
            if (!HitMath.touches(frame.hits.get(h), earlier[h], actor, cover)) continue;
            if (frame.hits.get(h) instanceof Hit.Gaze gaze && worldCover.test(gaze.eye(), actor)) continue;
            return true;
        }
        return false;
    }

    /** Heading helper: turns a point from the attack's space into another frame. */
    public static Vector3f turn(Vector3f point, float heading, Vector3f out) {
        float s = (float) Math.sin(heading);
        float c = (float) Math.cos(heading);
        return out.set(point.x * c + point.z * s, point.y, -point.x * s + point.z * c);
    }
}
