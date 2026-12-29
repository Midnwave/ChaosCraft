package com.blockforge.chaoscraft.services.performance;

import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmptyServerCleanupTest {

    @Test
    void whatNobodyUsesIsGoneAfterwards() throws Exception {
        byte[] used = new byte[1 << 20];
        WeakReference<byte[]> kept = new WeakReference<>(used);
        WeakReference<byte[]> left = new WeakReference<>(new byte[1 << 20]);
        EmptyServerCleanup.clean();
        assertNull(left.get());
        assertNotNull(kept.get());
        used[0] = 1;
    }
}