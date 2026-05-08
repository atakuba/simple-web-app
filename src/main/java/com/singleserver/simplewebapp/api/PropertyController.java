package com.singleserver.simplewebapp.api;

import com.singleserver.simplewebapp.api.dto.CommentRequest;
import com.singleserver.simplewebapp.api.dto.PropertyResponse;
import com.singleserver.simplewebapp.api.dto.ScofflawViolationsResponse;
import com.singleserver.simplewebapp.api.dto.SuccessResponse;
import com.singleserver.simplewebapp.service.PropertyService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/property")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    @Operation(summary = "Get property violation and scofflaw information by address")
    @GetMapping("/{address}/")
    public ResponseEntity<PropertyResponse> getProperty(
            @PathVariable String address
    ) {
        return ResponseEntity.ok(propertyService.getProperty(address));
    }

    @Operation(summary = "Create a comment for a property address")
    @PostMapping("/{address}/comments/")
    public ResponseEntity<SuccessResponse> createComment(
            @PathVariable String address,
            @Valid @RequestBody CommentRequest request
    ) {
        SuccessResponse response = propertyService.createComment(address, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "Get scofflaw addresses that had violations since a target date")
    @GetMapping("/scofflaws/violations")
    public ResponseEntity<ScofflawViolationsResponse> getScofflawViolations(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate since
    ) {
        return ResponseEntity.ok(
                propertyService.getScofflawAddressesWithViolationsSince(since)
        );
    }
}