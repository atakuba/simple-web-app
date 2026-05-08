package com.singleserver.simplewebapp.db;

import java.time.LocalDate;

public record ViolationRecord(
        Long id,
        String address,
        String addressKey,
        LocalDate violationDate,
        String violationCode,
        String violationStatus,
        String violationDescription,
        String violationInspectorComments
) {
}