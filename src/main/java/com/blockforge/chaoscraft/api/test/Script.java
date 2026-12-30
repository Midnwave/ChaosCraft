package com.blockforge.chaoscraft.api.test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A little play for a self-test: things that happen one after the other, some after a while and some once
 * something is so. What does not come about in time is a problem, and the play goes on without it.
 */
public final class Script {
    @FunctionalInterface
    private interface Step {
        /** @param age how many times it was asked before @return whether the next one may come */
        boolean tick(int age);
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private final Consumer<String> problems;
    private int age;

    /** @param problems hears in plain words what went wrong */
    public Script(Consumer<String> problems) {
        this.problems = problems;
    }

    /** Something that happens at once. */
    public Script then(Runnable what) {
        steps.add(age -> {
            what.run();
            return true;
        });
        return this;
    }

    public Script pause(int ticks) {
        steps.add(age -> age >= ticks);
        return this;
    }

    /** The same thing every tick, for a while. */
    public Script during(int ticks, Runnable each) {
        steps.add(age -> {
            if (age >= ticks) return true;
            each.run();
            return false;
        });
        return this;
    }

    /** Something that has to be so right now. */
    public Script expect(String otherwise, BooleanSupplier so) {
        steps.add(age -> {
            if (!so.getAsBoolean()) problems.accept(otherwise);
            return true;
        });
        return this;
    }

    /** Waits until something is so, but no longer than this many ticks. */
    public Script until(int most, String otherwise, BooleanSupplier so) {
        return until(most, () -> otherwise, so);
    }

    /** @param otherwise what went wrong, asked when that is clear */
    public Script until(int most, Supplier<String> otherwise, BooleanSupplier so) {
        steps.add(age -> {
            if (so.getAsBoolean()) return true;
            if (age < most) return false;
            problems.accept(otherwise.get());
            return true;
        });
        return this;
    }

    /** One tick. @return false once it is over */
    public boolean tick() {
        while (!steps.isEmpty() && steps.peek().tick(age)) {
            steps.poll();
            age = 0;
        }
        age++;
        return !steps.isEmpty();
    }
}
