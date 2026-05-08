package com.singleserver.simplewebapp.service;

import com.singleserver.simplewebapp.api.dto.*;
import com.singleserver.simplewebapp.api.exception.InvalidRequestException;
import com.singleserver.simplewebapp.api.exception.ResourceNotFoundException;
import com.singleserver.simplewebapp.db.PropertyRepository;
import com.singleserver.simplewebapp.db.ViolationRecord;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final AddressNormalizer addressNormalizer;
    private final InputSanitizer inputSanitizer;

    public PropertyService(
            PropertyRepository propertyRepository,
            AddressNormalizer addressNormalizer,
            InputSanitizer inputSanitizer
    ) {
        this.propertyRepository = propertyRepository;
        this.addressNormalizer = addressNormalizer;
        this.inputSanitizer = inputSanitizer;
    }

    @Cacheable(value = "properties", key = "#address")
    public PropertyResponse getProperty(String address) {
        String addressKey = normalizeAddressOrThrow(address);

        if (!propertyRepository.addressExists(addressKey)) {
            throw new ResourceNotFoundException("No property found for address: " + address);
        }

        List<ViolationRecord> violations = propertyRepository.findViolationsByAddressKey(addressKey);
        boolean scofflaw = propertyRepository.isScofflaw(addressKey);

        LocalDate lastViolationDate = violations.stream()
                .map(ViolationRecord::violationDate)
                .max(LocalDate::compareTo)
                .orElse(null);

        List<ViolationDto> violationDtos = violations.stream()
                .map(v -> new ViolationDto(
                        v.violationDate(),
                        v.violationCode(),
                        v.violationStatus(),
                        v.violationDescription(),
                        v.violationInspectorComments()
                ))
                .toList();

        String displayAddress = propertyRepository.findDisplayAddress(addressKey)
                .orElse(address);

        return new PropertyResponse(
                displayAddress,
                lastViolationDate,
                violationDtos.size(),
                violationDtos,
                scofflaw
        );
    }

    public SuccessResponse createComment(String address, CommentRequest request) {
        String addressKey = normalizeAddressOrThrow(address);

        if (!propertyRepository.addressExists(addressKey)) {
            throw new ResourceNotFoundException("No property found for address: " + address);
        }

        String cleanAuthor = inputSanitizer.clean(request.author());
        String cleanComment = inputSanitizer.clean(request.comment());

        if (!StringUtils.hasText(cleanAuthor)) {
            throw new InvalidRequestException("Author cannot be blank after sanitization");
        }

        if (!StringUtils.hasText(cleanComment)) {
            throw new InvalidRequestException("Comment cannot be blank after sanitization");
        }

        propertyRepository.insertComment(
                address,
                addressKey,
                cleanAuthor,
                cleanComment,
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        return new SuccessResponse("Comment created successfully");
    }

    @Cacheable(value = "scofflawViolations", key = "#since")
    public ScofflawViolationsResponse getScofflawAddressesWithViolationsSince(LocalDate since) {
        if (since == null) {
            throw new InvalidRequestException("Query parameter 'since' is required");
        }

        List<String> addresses = propertyRepository.findScofflawAddressesWithViolationsSince(since);
        return new ScofflawViolationsResponse(since, addresses);
    }

    private String normalizeAddressOrThrow(String address) {
        String addressKey = addressNormalizer.normalize(address);

        if (!StringUtils.hasText(addressKey)) {
            throw new InvalidRequestException("Address cannot be blank");
        }

        return addressKey;
    }
}