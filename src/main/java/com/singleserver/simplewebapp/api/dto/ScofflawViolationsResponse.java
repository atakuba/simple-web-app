package com.singleserver.simplewebapp.api.dto;

import java.time.LocalDate;
import java.util.List;

public record ScofflawViolationsResponse(
        LocalDate since,
        List<String> addresses
) {
}