package com.buildproof.service;

import java.util.ArrayList;
import java.util.List;

/** Output matches when it is equal line by line, ignoring line-ending style and trailing whitespace. */
public final class OutputComparator {
    private OutputComparator() {}

    public static boolean matches(String expected, String actual) {
        return normalize(expected).equals(normalize(actual));
    }

    static String normalize(String s) {
        if (s == null) return "";
        List<String> lines = new ArrayList<>(List.of(s.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1)));
        for (int i = 0; i < lines.size(); i++) {
            lines.set(i, lines.get(i).stripTrailing());
        }
        int end = lines.size();
        while (end > 0 && lines.get(end - 1).isEmpty()) end--;
        return String.join("\n", lines.subList(0, end));
    }
}
