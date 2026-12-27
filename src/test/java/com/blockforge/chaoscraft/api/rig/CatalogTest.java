package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The promises in {@link Checks}, for every attack of every mode. */
class CatalogTest {

    @TestFactory
    List<DynamicTest> everyModeKeepsItsPromises() throws IOException {
        Checks.Lists lists = Checks.Lists.from(Path.of("tools", "lists"));
        return Catalogs.all().entrySet().stream().map(mode -> DynamicTest.dynamicTest(mode.getKey(), () -> {
            Map<String, List<String>> problems = Checks.checkAll(mode.getValue(), Checks.FULL, lists);
            assertTrue(problems.isEmpty(), () -> problems.entrySet().stream()
                    .map(e -> e.getKey() + ": " + e.getValue()).collect(Collectors.joining("\n", "\n", "")));
        })).toList();
    }
}