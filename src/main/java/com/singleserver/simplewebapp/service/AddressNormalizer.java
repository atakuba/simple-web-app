package com.singleserver.simplewebapp.service;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;

@Component
public class AddressNormalizer {

    private static final Map<String, String> STREET_SUFFIXES = Map.ofEntries(
            Map.entry("STREET", "ST"),
            Map.entry("ST", "ST"),
            Map.entry("AVENUE", "AVE"),
            Map.entry("AVE", "AVE"),
            Map.entry("ROAD", "RD"),
            Map.entry("RD", "RD"),
            Map.entry("BOULEVARD", "BLVD"),
            Map.entry("BLVD", "BLVD"),
            Map.entry("DRIVE", "DR"),
            Map.entry("DR", "DR"),
            Map.entry("PLACE", "PL"),
            Map.entry("PL", "PL"),
            Map.entry("COURT", "CT"),
            Map.entry("CT", "CT")
    );

    private static final Map<String, String> DIRECTIONS = Map.ofEntries(
            Map.entry("NORTH", "N"),
            Map.entry("SOUTH", "S"),
            Map.entry("EAST", "E"),
            Map.entry("WEST", "W")
    );

    public String normalize(String address) {
        if (!StringUtils.hasText(address)) {
            return "";
        }

        String normalized = Normalizer.normalize(address, Normalizer.Form.NFKC)
                .toUpperCase(Locale.US)
                .replaceAll("[^A-Z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        String[] parts = normalized.split(" ");

        for (int i = 0; i < parts.length; i++) {
            parts[i] = DIRECTIONS.getOrDefault(parts[i], parts[i]);
            parts[i] = STREET_SUFFIXES.getOrDefault(parts[i], parts[i]);
        }

        return String.join(" ", parts)
                .replaceAll("\\s+", " ")
                .trim();
    }
}