package com.photoalbum.model;

public final class EvidenceTags {

    private final String unitCode;

    public EvidenceTags(String unitCode) {
        this.unitCode = normalizeUnitCode(unitCode);
    }

    public String getUnitCode() {
        return unitCode;
    }

    public static String normalizeUnitCode(String unitCode) {
        if (unitCode == null) {
            return null;
        }

        int start = 0;
        int end = unitCode.length();
        while (start < end && isWhitespace(unitCode.codePointAt(start))) {
            start += Character.charCount(unitCode.codePointAt(start));
        }
        while (end > start && isWhitespace(unitCode.codePointBefore(end))) {
            end -= Character.charCount(unitCode.codePointBefore(end));
        }
        if (start == end) {
            return null;
        }
        if (unitCode.codePointCount(start, end) > 32) {
            throw new IllegalArgumentException("Unit code must be at most 32 characters.");
        }
        return unitCode.substring(start, end);
    }

    private static boolean isWhitespace(int codePoint) {
        return Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint);
    }
}
