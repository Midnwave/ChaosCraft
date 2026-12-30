package com.blockforge.chaoscraft.api.mode;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Which commands players may use while a mode runs. */
final class CommandRules {
    private CommandRules() {}

    /**
     * @param typed   what they typed, like "/home bed"
     * @param allowed the only ones that work, like "msg", or "cc flashing" for one part of a command. Empty = all of them
     * @param blocked those that do not work
     * @return the command they may not use, like "home", or null when they may
     */
    static String refused(String typed, List<String> allowed, List<String> blocked) {
        List<String> words = words(typed);
        if (words.isEmpty()) return null;
        String command = words.getFirst();
        if (blocked.stream().anyMatch(name -> words(name).equals(List.of(command)))) return command;
        if (allowed.isEmpty() || allowed.stream().map(CommandRules::words).anyMatch(name -> begins(words, name))) return null;
        return command;
    }

    private static boolean begins(List<String> typed, List<String> allowed) {
        return !allowed.isEmpty() && typed.size() >= allowed.size() && typed.subList(0, allowed.size()).equals(allowed);
    }

    /** "/essentials:HOME bed" is home, bed. */
    private static List<String> words(String line) {
        String text = line.strip().toLowerCase(Locale.ROOT);
        if (text.startsWith("/")) text = text.substring(1);
        if (text.isBlank()) return List.of();
        String[] words = text.strip().split("\\s+");
        words[0] = words[0].substring(words[0].indexOf(':') + 1);
        return Arrays.asList(words);
    }
}
