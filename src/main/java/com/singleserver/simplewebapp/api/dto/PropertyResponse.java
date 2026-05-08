package com.singleserver.simplewebapp.api.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;

public record PropertyResponse(
        String address,
        LocalDate lastViolationDate,
        int totalViolationCount,
        List<ViolationDto> violations,

        @JsonProperty("SCOFFLAW")
        boolean scofflaw
) {
}