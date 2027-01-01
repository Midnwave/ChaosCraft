package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.api.combat.Limit;
import com.blockforge.chaoscraft.web.BossFields;
import com.blockforge.chaoscraft.web.BossFields.Kind;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/**
 * A number or a switch of a mode: where its file keeps it, what it is called on the panel, and what it may
 * be. A mode has an enum of them, and its file and its tab on the panel are both made from that.
 */
public interface ModeSetting {

    BossFields.Field field();

    default String path() {
        return field().path();
    }

    /** What the file has for it, held inside its range; the usual value when the file has none. */
    default double read(ConfigurationSection file) {
        BossFields.Field field = field();
        if (field.kind() == Kind.SWITCH) return file.getBoolean(path(), field.fallback() != 0) ? 1 : 0;
        return Math.max(field.min(), Math.min(field.max(), file.getDouble(path(), field.fallback())));
    }

    /** Puts its usual value in the file, with a comment that says what it is and what it may be. */
    default void write(ConfigurationSection file) {
        BossFields.Field field = field();
        file.set(path(), switch (field.kind()) {
            case SWITCH -> field.fallback() != 0;
            case WHOLE, TICKS -> (int) field.fallback();
            default -> field.fallback();
        });
        describe(file);
    }

    /** Says in the file what it is, what it does and what it may be. What it is set to stays as it is. @return did the file say something else about it until now? */
    default boolean describe(ConfigurationSection file) {
        BossFields.Field field = field();
        String what = field.label() + "." + (field.help().isEmpty() ? "" : " " + field.help());
        String unit = field.kind() == Kind.TICKS ? " ticks (20 = 1 second)" : "";
        List<String> says = field.kind() == Kind.SWITCH ? List.of(what)
                : List.of(what, Limit.range(field.min(), field.max()) + unit + ", usually " + Limit.plain(field.fallback()) + ".");
        if (says.equals(file.getComments(path()))) return false;
        file.setComments(path(), says);
        return true;
    }
}
