package com.buildproof.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OutputComparatorTest {

    @Test
    void ignoresTrailingNewlinesAndWhitespace() {
        assertTrue(OutputComparator.matches("1\n2\nFizz", "1  \r\n2\r\nFizz\n\n"));
    }

    @Test
    void emptyEqualsEmpty() {
        assertTrue(OutputComparator.matches("", "\n"));
    }

    @Test
    void differentTextFails() {
        assertFalse(OutputComparator.matches("7", "8"));
    }

    @Test
    void leadingWhitespaceAndInnerBlankLinesMatter() {
        assertFalse(OutputComparator.matches("a\nb", " a\nb"));
        assertFalse(OutputComparator.matches("a\nb", "a\n\nb"));
    }
}
