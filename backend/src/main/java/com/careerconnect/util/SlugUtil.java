package com.careerconnect.util;

import java.util.Locale;
import java.util.UUID;

public final class SlugUtil {

    private SlugUtil() {}

    public static String toSlug(String input) {
        if (input == null || input.isBlank()) {
            return UUID.randomUUID().toString().substring(0, 8);
        }
        String normalized = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return normalized.isBlank() ? UUID.randomUUID().toString().substring(0, 8) : normalized;
    }

    public static String toUniqueSlug(String input) {
        return toSlug(input) + "-" + UUID.randomUUID().toString().substring(0, 6);
    }
}
