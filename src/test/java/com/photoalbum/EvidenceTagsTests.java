package com.photoalbum;

import com.photoalbum.model.EvidenceTags;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class EvidenceTagsTests {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t\r\n", "\u00a0\u2003\u202f\u3000"})
    void missingOrUnicodeWhitespaceUnitsAreAbsent(String input) {
        assertNull(EvidenceTags.normalizeUnitCode(input));
    }

    @Test
    void trimsUnicodeEdgesWithoutChangingCaseInternalSpacesOrPunctuation() {
        EvidenceTags tags = new EvidenceTags("\u00a0\tUnit  03/%_ <&>\u3000\n");

        assertEquals("Unit  03/%_ <&>", tags.getUnitCode());
        assertEquals("Unit\u00a003", EvidenceTags.normalizeUnitCode(" Unit\u00a003 "));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 32})
    void acceptsTheExactCodePointBoundariesIncludingSupplementaryCharacters(int count) {
        String input = codePoints(0x1f600, count);

        assertEquals(input, EvidenceTags.normalizeUnitCode("\u2003" + input + "\u00a0"));
    }

    @ParameterizedTest
    @ValueSource(ints = {'A', 0x1f600})
    void rejectsThirtyThreeCodePointsWithoutTruncatingOrEchoingTheInput(int codePoint) {
        String input = codePoints(codePoint, 33);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new EvidenceTags(" " + input + " "));

        assertEquals("Unit code must be at most 32 characters.", error.getMessage());
        assertFalse(error.getMessage().contains(input));
    }

    private String codePoints(int codePoint, int count) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < count; i++) {
            text.appendCodePoint(codePoint);
        }
        return text.toString();
    }
}
