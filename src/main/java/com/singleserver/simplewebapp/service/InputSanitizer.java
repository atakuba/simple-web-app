package com.singleserver.simplewebapp.service;

import org.springframework.stereotype.Component;

@Component
public class InputSanitizer {

    public String clean(String value) {
        if (value == null) {
            return "";
        }

        return value
                .trim()
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .replaceAll("<[^>]*>", "")
                .replaceAll("\\s+", " ")
                .trim();
    }
}