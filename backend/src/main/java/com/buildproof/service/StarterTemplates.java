package com.buildproof.service;

import com.buildproof.domain.Language;

/** Default editor contents when an author does not supply starter code for a language. */
public final class StarterTemplates {
    private StarterTemplates() {}

    public static String defaultFor(Language language) {
        return switch (language) {
            case JAVA -> """
                    import java.util.*;

                    public class Main {
                        public static void main(String[] args) {
                            Scanner in = new Scanner(System.in);
                            // Read the input with `in`, then print your answer.
                        }
                    }
                    """;
            case JAVASCRIPT -> """
                    const lines = require('fs').readFileSync(0, 'utf8').split('\\n');
                    // Read the input from `lines`, then print your answer with console.log.
                    """;
            case PYTHON -> """
                    import sys

                    lines = sys.stdin.read().split("\\n")
                    # Read the input from `lines`, then print your answer.
                    """;
        };
    }
}
