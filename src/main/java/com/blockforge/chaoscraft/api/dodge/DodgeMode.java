package com.blockforge.chaoscraft.api.dodge;

/** A mode whose attacks are sent by a {@link DodgeDirector}. */
public interface DodgeMode {
    DodgeDirector getDirector();
}
