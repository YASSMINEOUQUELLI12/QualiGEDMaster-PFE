package com.qualiged.document.search;

import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Builds MySQL FULLTEXT query strings for {@code MATCH(title, description, contenu)}.
 */
public final class FullTextQueryBuilder {

    private static final Pattern BOOLEAN_METACHAR = Pattern.compile("[+\\-><()~*\"@&|]");
    private static final int PREFIX_MIN_LENGTH = 3;

    private FullTextQueryBuilder() {
    }

    /**
     * BOOLEAN MODE query ({@code +token*}), or null when input is empty / only noise.
     */
    public static String toBooleanModeQuery(String userInput) {
        if (!StringUtils.hasText(userInput)) {
            return null;
        }
        String[] parts = userInput.trim().split("\\s+");
        List<String> clauses = new ArrayList<>();
        for (String raw : parts) {
            String cleaned = BOOLEAN_METACHAR.matcher(raw).replaceAll(" ").trim();
            if (!StringUtils.hasText(cleaned)) {
                continue;
            }
            cleaned = cleaned.replaceAll("\\s+", " ").trim();
            String escaped = cleaned.replace("\"", "");
            if (escaped.length() >= PREFIX_MIN_LENGTH) {
                clauses.add("+" + escaped + "*");
            } else if (!escaped.isEmpty()) {
                clauses.add("+" + escaped);
            }
        }
        if (clauses.isEmpty()) {
            return null;
        }
        return String.join(" ", clauses);
    }

    /**
     * Raw text for NATURAL LANGUAGE MODE (searches title, description, contenu together).
     */
    public static String toNaturalLanguageQuery(String userInput) {
        if (!StringUtils.hasText(userInput)) {
            return null;
        }
        return userInput.trim();
    }

    public static boolean hasSearchableText(String userInput) {
        return StringUtils.hasText(userInput);
    }
}
