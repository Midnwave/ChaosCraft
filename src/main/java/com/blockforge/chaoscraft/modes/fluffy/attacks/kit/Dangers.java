package com.blockforge.chaoscraft.modes.fluffy.attacks.kit;

import com.blockforge.chaoscraft.api.rig.Hit;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** A diary of what hurts and when, so the warnings and the coach can read ahead. */
public final class Dangers {
    private record Span(int from, int to, IntFunction<Hit> zone) {}

    private final List<Span> spans = new ArrayList<>();

    /** Hurts from tick {@code from} up to but not including {@code to}, wherever the function puts it. */
    public void add(int from, int to, IntFunction<Hit> zone) {
        spans.add(new Span(from, to, zone));
    }

    public void add(int from, int to, Hit zone) {
        add(from, to, t -> zone);
    }

    public List<Hit> at(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Span span : spans) {
            if (t < span.from() || t >= span.to()) continue;
            Hit hit = span.zone().apply(t);
            if (hit != null) hits.add(hit);
        }
        return hits;
    }
}
