package com.blockforge.chaoscraft.services.performance;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelTextCacheTest {

    /** Built like ModelEngine's: a list of readers, one of which remembers texts. */
    public static class Generator {
        final Reader reader = new Reader();

        public List<Object> getParsers() {
            return List.of("a reader without a cache", reader);
        }
    }

    public static class Reader {
        private final ConcurrentHashMap<String, String> bbmodelCache = new ConcurrentHashMap<>(Map.of("a", "{}", "b", "{}"));
        private final ConcurrentHashMap<String, String> other = new ConcurrentHashMap<>(Map.of("c", "{}"));
    }

    @Test
    void onlyTheTextsGo() throws Exception {
        Generator generator = new Generator();
        assertEquals(2, ModelTextCache.drop(generator));
        assertEquals(0, generator.reader.bbmodelCache.size());
        assertEquals(1, generator.reader.other.size());
        assertEquals(0, ModelTextCache.drop(generator));
    }

    @Test
    void anotherKindOfGeneratorIsLeftAlone() {
        assertThrows(NoSuchMethodException.class, () -> ModelTextCache.drop(new Object()));
    }
}