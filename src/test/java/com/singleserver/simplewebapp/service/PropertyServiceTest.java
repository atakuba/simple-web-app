package com.singleserver.simplewebapp.service;

import com.singleserver.simplewebapp.api.dto.PropertyResponse;
import com.singleserver.simplewebapp.api.exception.ResourceNotFoundException;
import com.singleserver.simplewebapp.db.PropertyRepository;
import com.singleserver.simplewebapp.db.ViolationRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PropertyServiceTest {

    private final PropertyRepository repository = mock(PropertyRepository.class);
    private final AddressNormalizer normalizer = new AddressNormalizer();
    private final InputSanitizer sanitizer = new InputSanitizer();

    private final PropertyService service = new PropertyService(
            repository,
            normalizer,
            sanitizer
    );

    @Test
    void shouldReturnPropertyResponseWhenAddressExists() {
        String address = "123 North Main Street";
        String addressKey = "123 N MAIN ST";

        when(repository.addressExists(addressKey)).thenReturn(true);
        when(repository.isScofflaw(addressKey)).thenReturn(true);
        when(repository.findDisplayAddress(addressKey)).thenReturn(Optional.of("123 N MAIN ST"));
        when(repository.findViolationsByAddressKey(addressKey)).thenReturn(List.of(
                new ViolationRecord(
                        1L,
                        "123 N MAIN ST",
                        addressKey,
                        LocalDate.of(2024, 5, 1),
                        "CN001",
                        "OPEN",
                        "Test description",
                        "Test inspector comments"
                )
        ));

        PropertyResponse response = service.getProperty(address);

        assertEquals("123 N MAIN ST", response.address());
        assertEquals(1, response.totalViolationCount());
        assertEquals(LocalDate.of(2024, 5, 1), response.lastViolationDate());
        assertTrue(response.scofflaw());
    }

    @Test
    void shouldThrowNotFoundWhenAddressDoesNotExist() {
        String address = "999 Unknown Street";
        String addressKey = "999 UNKNOWN ST";

        when(repository.addressExists(addressKey)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.getProperty(address));
    }
}