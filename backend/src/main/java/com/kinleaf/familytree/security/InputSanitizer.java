package com.kinleaf.familytree.security;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class InputSanitizer {

    public static final Set<String> SUPPORTED_LANGUAGES = Set.of(
            "en", "hi", "te", "ta", "kn", "ml", "mr", "bn", "gu", "pa", "or", "ur"
    );

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\r\n\t]]");
    private static final Pattern ANGLE_BRACKETS = Pattern.compile("[<>]");

    private InputSanitizer() {}

    public static String cleanText(String input, int maxLength) {
        if (input == null) {
            return null;
        }
        String cleaned = CONTROL_CHARS.matcher(input).replaceAll("")
                .replace('\u0000', ' ')
                .trim();
        // Strip angle brackets to prevent raw HTML markup injection in plain-text fields
        cleaned = ANGLE_BRACKETS.matcher(cleaned).replaceAll("");
        if (cleaned.length() > maxLength) {
            cleaned = cleaned.substring(0, maxLength).trim();
        }
        return cleaned.isEmpty() ? null : cleaned;
    }

    public static String cleanSingleLine(String input, int maxLength) {
        String cleaned = cleanText(input, maxLength);
        if (cleaned == null) {
            return null;
        }
        cleaned = cleaned.replaceAll("[\\r\\n]+", " ").trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    public static Map<String, String> cleanLocalizedNames(Map<String, String> rawMap) {
        Map<String, String> result = new LinkedHashMap<>();
        if (rawMap == null) {
            return result;
        }
        for (Map.Entry<String, String> entry : rawMap.entrySet()) {
            if (entry.getKey() == null) continue;
            String lang = entry.getKey().trim().toLowerCase();
            if (!SUPPORTED_LANGUAGES.contains(lang)) continue;
            String val = cleanSingleLine(entry.getValue(), 120);
            if (val != null) {
                result.put(lang, val);
            }
        }
        return result;
    }

    public static String normalizeLanguage(String lang) {
        if (lang == null) return "en";
        String normalized = lang.trim().toLowerCase();
        return SUPPORTED_LANGUAGES.contains(normalized) ? normalized : "en";
    }
}
