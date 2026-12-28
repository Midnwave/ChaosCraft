package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.rig.Checks;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import com.blockforge.chaoscraft.modes.tutorial.attacks.dodge.TutorialCatalog;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** The fake players of /cc modes (mode) selftest: they say the same as the tests here, and always come to an end. */
class FairPlayTest {
    private static final List<DodgeSpec> SOME = TutorialCatalog.ALL.subList(0, 4);
    private static final Checks.Depth SHORT = new Checks.Depth(2, 2, 1, 1, 2);

    private final BlockingQueue<String> said = new LinkedBlockingQueue<>();

    @AfterEach
    void stop() {
        FairPlay.stop();
    }

    /** Everything up to the last word. */
    private List<String> untilTheEnd() throws InterruptedException {
        List<String> lines = new ArrayList<>();
        while (true) {
            String line = said.poll(60, TimeUnit.SECONDS);
            assertNotNull(line, "it never ended, after " + lines);
            lines.add(line);
            if (line.startsWith("Fair-play test passed") || line.startsWith("Fair-play test FAILED")) return lines;
        }
    }

    @Test
    void theyFindWhatTheTestsFind() throws InterruptedException {
        boolean fine = Checks.checkAll(SOME, SHORT, Checks.Lists.none()).isEmpty();
        FairPlay.play("tutorial", SOME, SHORT, Checks.Lists.none(), () -> false, said::add);
        List<String> lines = untilTheEnd();
        assertTrue(lines.getFirst().contains("all 4 attacks of tutorial"), lines.getFirst());
        assertEquals(fine, lines.getLast().startsWith("Fair-play test passed"), lines.toString());
    }

    @Test
    void whatIsWrongIsSaidForEachAttack() throws InterruptedException {
        var noBlocks = new Checks.Lists(Set.of("NOT_A_BLOCK_THEY_USE"), Set.of(), Set.of(), Map.of());
        FairPlay.play("tutorial", SOME, SHORT, noBlocks, () -> false, said::add);
        List<String> lines = untilTheEnd();
        assertTrue(lines.getLast().startsWith("Fair-play test FAILED"), lines.toString());
        assertTrue(lines.stream().anyMatch(line -> line.contains("PROBLEM") && line.contains("unknown block")), lines.toString());
    }

    @Test
    void onlyOnceAtATimeForEachMode() throws InterruptedException {
        CountDownLatch go = new CountDownLatch(1);
        FairPlay.play("tutorial", SOME, SHORT, Checks.Lists.none(), () -> {
            try {
                go.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return false;
        }, said::add);
        List<String> second = new ArrayList<>();
        FairPlay.play("tutorial", SOME, SHORT, Checks.Lists.none(), () -> false, second::add);
        assertEquals(1, second.size());
        assertTrue(second.getFirst().contains("already"), second.toString());
        go.countDown();
        untilTheEnd();
        FairPlay.play("tutorial", SOME, SHORT, Checks.Lists.none(), () -> false, said::add);
        untilTheEnd();
    }

    @Test
    void theFlagIsFoundWhereverItIs() {
        assertTrue(RigSelfTest.isQuick(new String[]{"selftest", "--quick"}));
        assertTrue(RigSelfTest.isQuick(new String[]{"selftest", "100", "-20", "--QUICK"}));
        assertFalse(RigSelfTest.isQuick(new String[]{"selftest"}));
    }
}