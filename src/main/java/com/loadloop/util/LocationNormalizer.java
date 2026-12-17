package com.loadloop.util;

import java.util.Locale;
import java.util.Map;

/**
 * Normalizes city/location names for consistent matching across LoadLoop.
 * Keeps the architecture clean for future GPS / geocoding integration.
 */
public final class LocationNormalizer {

    private static final Map<String, String> CITY_ALIASES = Map.ofEntries(
            Map.entry("blr", "bengaluru"),
            Map.entry("bangalore", "bengaluru"),
            Map.entry("bom", "mumbai"),
            Map.entry("bombay", "mumbai"),
            Map.entry("del", "delhi"),
            Map.entry("new delhi", "delhi"),
            Map.entry("ncr", "delhi"),
            Map.entry("hyd", "hyderabad"),
            Map.entry("chn", "chennai"),
            Map.entry("madras", "chennai"),
            Map.entry("pun", "pune"),
            Map.entry("ccu", "kolkata"),
            Map.entry("calcutta", "kolkata"),
            Map.entry("amd", "ahmedabad"),
            Map.entry("jai", "jaipur"),
            Map.entry("srt", "surat"),
            Map.entry("ngp", "nagpur"),
            Map.entry("ind", "indore"),
            Map.entry("cok", "kochi"),
            Map.entry("cochin", "kochi"),
            Map.entry("cbe", "coimbatore"),
            Map.entry("vsk", "visakhapatnam"),
            Map.entry("vizag", "visakhapatnam"),
            Map.entry("lko", "lucknow"),
            Map.entry("chd", "chandigarh")
    );

    private LocationNormalizer() {
    }

    /**
     * Converts raw user location input (e.g., "Mumbai, MH", "BLR", "New Delhi ")
     * into a canonical lowercase location token.
     */
    public static String normalize(String rawLocation) {
        if (rawLocation == null || rawLocation.isBlank()) {
            return "";
        }
        String cleaned = rawLocation.trim().toLowerCase(Locale.ROOT);
        // If user enters "City, State", keep the primary city segment for matching
        int commaIdx = cleaned.indexOf(',');
        if (commaIdx > 0) {
            cleaned = cleaned.substring(0, commaIdx).trim();
        }
        cleaned = cleaned.replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        return CITY_ALIASES.getOrDefault(cleaned, cleaned);
    }

    /**
     * Checks whether two normalized locations represent an exact or substring/regional match.
     */
    public static boolean isMatch(String normalizedA, String normalizedB) {
        if (normalizedA == null || normalizedB == null || normalizedA.isBlank() || normalizedB.isBlank()) {
            return false;
        }
        return normalizedA.equals(normalizedB)
                || normalizedA.contains(normalizedB)
                || normalizedB.contains(normalizedA);
    }
}
