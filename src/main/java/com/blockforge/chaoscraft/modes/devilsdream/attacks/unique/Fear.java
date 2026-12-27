package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What an attack does with dread. It never hands a player more than two stacks of its own. */
final class Fear {
    private static final int MOST = 2;

    private final Stage stage;
    private final Map<UUID, Integer> given = new HashMap<>();

    Fear(Stage stage) {
        this.stage = stage;
    }

    int of(Actor actor) {
        return stage.stacks(actor);
    }

    /** The most dread anyone here carries. */
    int worst() {
        int most = 0;
        for (Actor actor : stage.actors) most = Math.max(most, of(actor));
        return most;
    }

    /** Who the dream smells first: the most frightened, or else the one it came for. */
    Actor prey() {
        Actor prey = stage.target;
        for (Actor actor : stage.actors) if (of(actor) > of(prey)) prey = actor;
        return prey;
    }

    void frighten(Frame f, Actor actor) {
        if (given.merge(actor.id, 1, Integer::sum) > MOST) return;
        f.affect("dread", 1, actor.pos.x, actor.pos.z, 0.2f);
        f.sound("entity.warden.heartbeat", actor.pos.x, 1, actor.pos.z, 2f, 1.2f);
    }

    void frightenAll(Frame f) {
        for (Actor actor : stage.actors) frighten(f, actor);
    }

    void soothe(Actor actor) {
        stage.release(actor);
    }

    void sootheAll() {
        for (Actor actor : stage.actors) stage.release(actor);
    }
}
