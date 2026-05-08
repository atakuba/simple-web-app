package com.singleserver.simplewebapp.api.dto;

import java.time.LocalDate;

public record ViolationDto(
        LocalDate date,
        String code,
        String status,
        String description,
        String inspectorComments
) {
}