package com.singleserver.simplewebapp.ingestion;

import com.singleserver.simplewebapp.config.CsvImportProperties;
import com.singleserver.simplewebapp.service.AddressNormalizer;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Component
public class CsvImporter implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CsvImporter.class);

    private final CsvImportProperties properties;
    private final AddressNormalizer addressNormalizer;
    private final NamedParameterJdbcTemplate namedJdbc;
    private final JdbcTemplate jdbc;

    public CsvImporter(
            CsvImportProperties properties,
            AddressNormalizer addressNormalizer,
            NamedParameterJdbcTemplate namedJdbc,
            JdbcTemplate jdbc
    ) {
        this.properties = properties;
        this.addressNormalizer = addressNormalizer;
        this.namedJdbc = namedJdbc;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (!properties.enabled()) {
            log.info("CSV import is disabled.");
            return;
        }

        if (countRows("building_violations") > 0 || countRows("scofflaw_properties") > 0) {
            log.info("CSV import skipped because database already contains imported rows.");
            return;
        }

        importViolations(properties.violationsFile());
        importScofflaws(properties.scofflawsFile());
    }

    private int countRows(String tableName) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM " + tableName, Integer.class);
        return count == null ? 0 : count;
    }

    private void importViolations(Resource resource) throws Exception {
        log.info("Starting building violations CSV import from {}", resource.getDescription());

        List<MapSqlParameterSource> batch = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)
        )) {
            Iterable<CSVRecord> records = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setTrim(true)
                    .setIgnoreSurroundingSpaces(true)
                    .build()
                    .parse(reader);

            for (CSVRecord record : records) {
                String address = value(record, "ADDRESS", "Address", "address");
                String dateRaw = value(record, "VIOLATION DATE", "Violation Date", "violation_date");
                LocalDate violationDate = parseDate(dateRaw);

                if (!StringUtils.hasText(address) || violationDate == null) {
                    log.debug("Skipping violation row {} because address/date is missing", record.getRecordNumber());
                    continue;
                }

                if (violationDate.isBefore(LocalDate.of(2024, 1, 1))) {
                    continue;
                }

                String sourceViolationId = value(
                        record,
                        "VIOLATION ID",
                        "Violation ID",
                        "violation_id",
                        "ID",
                        "id"
                );

                String violationCode = value(record, "VIOLATION CODE", "Violation Code", "violation_code");
                String violationStatus = value(record, "VIOLATION STATUS", "Violation Status", "violation_status");
                String violationDescription = value(record, "VIOLATION DESCRIPTION", "Violation Description", "violation_description");
                String inspectorComments = value(
                        record,
                        "VIOLATION INSPECTOR COMMENTS",
                        "Violation Inspector Comments",
                        "violation_inspector_comments",
                        "INSPECTOR COMMENTS",
                        "Inspector Comments"
                );

                String addressKey = addressNormalizer.normalize(address);

                if (!StringUtils.hasText(sourceViolationId)) {
                    sourceViolationId = generatedId(addressKey, violationDate.toString(), violationCode, violationDescription);
                }

                batch.add(new MapSqlParameterSource()
                        .addValue("sourceViolationId", sourceViolationId)
                        .addValue("address", clean(address))
                        .addValue("addressKey", addressKey)
                        .addValue("violationDate", violationDate)
                        .addValue("violationCode", clean(violationCode))
                        .addValue("violationStatus", clean(violationStatus))
                        .addValue("violationDescription", clean(violationDescription))
                        .addValue("violationInspectorComments", clean(inspectorComments)));

                if (batch.size() >= 1000) {
                    insertViolationBatch(batch);
                    batch.clear();
                }
            }
        }

        if (!batch.isEmpty()) {
            insertViolationBatch(batch);
        }

        log.info("Completed building violations CSV import.");
    }

    private void importScofflaws(Resource resource) throws Exception {
        log.info("Starting scofflaw CSV import from {}", resource.getDescription());

        List<MapSqlParameterSource> batch = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)
        )) {
            Iterable<CSVRecord> records = CSVFormat.DEFAULT.builder()
                    .setHeader()
                    .setSkipHeaderRecord(true)
                    .setTrim(true)
                    .setIgnoreSurroundingSpaces(true)
                    .build()
                    .parse(reader);

            for (CSVRecord record : records) {
                String address = value(
                        record,
                        "ADDRESS",
                        "Address",
                        "address",
                        "PROPERTY ADDRESS",
                        "Property Address",
                        "property_address"
                );

                if (!StringUtils.hasText(address)) {
                    log.debug("Skipping scofflaw row {} because address is missing", record.getRecordNumber());
                    continue;
                }

                String addressKey = addressNormalizer.normalize(address);

                String sourceRecordId = value(
                        record,
                        "ID",
                        "id",
                        "CASE NUMBER",
                        "Case Number",
                        "case_number",
                        "ACCOUNT NUMBER",
                        "Account Number",
                        "account_number"
                );

                if (!StringUtils.hasText(sourceRecordId)) {
                    sourceRecordId = generatedId(addressKey);
                }

                batch.add(new MapSqlParameterSource()
                        .addValue("sourceRecordId", clean(sourceRecordId))
                        .addValue("address", clean(address))
                        .addValue("addressKey", addressKey));

                if (batch.size() >= 1000) {
                    insertScofflawBatch(batch);
                    batch.clear();
                }
            }
        }

        if (!batch.isEmpty()) {
            insertScofflawBatch(batch);
        }

        log.info("Completed scofflaw CSV import.");
    }

    private void insertViolationBatch(List<MapSqlParameterSource> batch) {
        String sql = """
                INSERT INTO building_violations (
                    source_violation_id,
                    address,
                    address_key,
                    violation_date,
                    violation_code,
                    violation_status,
                    violation_description,
                    violation_inspector_comments
                )
                VALUES (
                    :sourceViolationId,
                    :address,
                    :addressKey,
                    :violationDate,
                    :violationCode,
                    :violationStatus,
                    :violationDescription,
                    :violationInspectorComments
                )
                ON CONFLICT (source_violation_id) DO UPDATE SET
                    address = EXCLUDED.address,
                    address_key = EXCLUDED.address_key,
                    violation_date = EXCLUDED.violation_date,
                    violation_code = EXCLUDED.violation_code,
                    violation_status = EXCLUDED.violation_status,
                    violation_description = EXCLUDED.violation_description,
                    violation_inspector_comments = EXCLUDED.violation_inspector_comments
                """;

        namedJdbc.batchUpdate(sql, batch.toArray(MapSqlParameterSource[]::new));
    }

    private void insertScofflawBatch(List<MapSqlParameterSource> batch) {
        String sql = """
                INSERT INTO scofflaw_properties (
                    source_record_id,
                    address,
                    address_key
                )
                VALUES (
                    :sourceRecordId,
                    :address,
                    :addressKey
                )
                ON CONFLICT (address_key) DO UPDATE SET
                    source_record_id = EXCLUDED.source_record_id,
                    address = EXCLUDED.address
                """;

        namedJdbc.batchUpdate(sql, batch.toArray(MapSqlParameterSource[]::new));
    }

    private String value(CSVRecord record, String... possibleNames) {
        Map<String, String> map = record.toMap();

        for (String possibleName : possibleNames) {
            String normalizedPossibleName = normalizeHeader(possibleName);

            for (String actualHeader : map.keySet()) {
                if (normalizeHeader(actualHeader).equals(normalizedPossibleName)) {
                    return blankToNull(record.get(actualHeader));
                }
            }
        }

        return null;
    }

    private String normalizeHeader(String header) {
        if (header == null) {
            return "";
        }

        return header
                .trim()
                .toLowerCase(Locale.US)
                .replace("_", " ")
                .replace("-", " ")
                .replaceAll("\\s+", " ");
    }

    private LocalDate parseDate(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }

        String value = raw.trim();

        List<DateTimeFormatter> dateFormats = List.of(
                DateTimeFormatter.ISO_LOCAL_DATE,
                DateTimeFormatter.ofPattern("M/d/yyyy"),
                DateTimeFormatter.ofPattern("MM/dd/yyyy")
        );

        for (DateTimeFormatter formatter : dateFormats) {
            try {
                return LocalDate.parse(value, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }

        List<DateTimeFormatter> dateTimeFormats = List.of(
                DateTimeFormatter.ofPattern("M/d/yyyy h:mm:ss a"),
                DateTimeFormatter.ofPattern("MM/dd/yyyy h:mm:ss a"),
                DateTimeFormatter.ISO_LOCAL_DATE_TIME
        );

        for (DateTimeFormatter formatter : dateTimeFormats) {
            try {
                return LocalDateTime.parse(value, formatter).toLocalDate();
            } catch (DateTimeParseException ignored) {
            }
        }

        return null;
    }

    private String clean(String value) {
        return blankToNull(value == null ? null : value.trim());
    }

    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String generatedId(String... values) {
        String joined = String.join("|", Arrays.stream(values)
                .filter(Objects::nonNull)
                .toList());

        return "generated-" + UUID.nameUUIDFromBytes(joined.getBytes(StandardCharsets.UTF_8));
    }
}