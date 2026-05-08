package com.singleserver.simplewebapp.db;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class PropertyRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public PropertyRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean addressExists(String addressKey) {
        String sql = """
        SELECT
            EXISTS (
                SELECT 1
                FROM building_violations
                WHERE address_key = :addressKey
            )
            OR
            EXISTS (
                SELECT 1
                FROM scofflaw_properties
                WHERE address_key = :addressKey
            )
        """;

        Boolean exists = jdbc.queryForObject(
                sql,
                new MapSqlParameterSource("addressKey", addressKey),
                Boolean.class
        );

        return Boolean.TRUE.equals(exists);
    }

    public List<ViolationRecord> findViolationsByAddressKey(String addressKey) {
        String sql = """
                SELECT
                    id,
                    address,
                    address_key,
                    violation_date,
                    violation_code,
                    violation_status,
                    violation_description,
                    violation_inspector_comments
                FROM building_violations
                WHERE address_key = :addressKey
                ORDER BY violation_date DESC
                """;

        return jdbc.query(
                sql,
                new MapSqlParameterSource("addressKey", addressKey),
                this::mapViolation
        );
    }

    public boolean isScofflaw(String addressKey) {
        String sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM scofflaw_properties
                    WHERE address_key = :addressKey
                )
                """;

        Boolean exists = jdbc.queryForObject(
                sql,
                new MapSqlParameterSource("addressKey", addressKey),
                Boolean.class
        );

        return Boolean.TRUE.equals(exists);
    }

    public Optional<String> findDisplayAddress(String addressKey) {
        String sql = """
                SELECT address
                FROM building_violations
                WHERE address_key = :addressKey

                UNION

                SELECT address
                FROM scofflaw_properties
                WHERE address_key = :addressKey

                LIMIT 1
                """;

        List<String> addresses = jdbc.queryForList(
                sql,
                new MapSqlParameterSource("addressKey", addressKey),
                String.class
        );

        return addresses.stream().findFirst();
    }

    public void insertComment(
            String address,
            String addressKey,
            String author,
            String commentText,
            OffsetDateTime createdAt
    ) {
        String sql = """
                INSERT INTO property_comments (
                    address,
                    address_key,
                    author,
                    comment_text,
                    created_at
                )
                VALUES (
                    :address,
                    :addressKey,
                    :author,
                    :commentText,
                    :createdAt
                )
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("address", address)
                .addValue("addressKey", addressKey)
                .addValue("author", author)
                .addValue("commentText", commentText)
                .addValue("createdAt", createdAt);

        jdbc.update(sql, params);
    }

    public List<String> findScofflawAddressesWithViolationsSince(LocalDate since) {
        String sql = """
                SELECT DISTINCT s.address
                FROM scofflaw_properties s
                INNER JOIN building_violations v
                    ON s.address_key = v.address_key
                WHERE v.violation_date >= :since
                ORDER BY s.address
                """;

        return jdbc.queryForList(
                sql,
                new MapSqlParameterSource("since", since),
                String.class
        );
    }

    private ViolationRecord mapViolation(ResultSet rs, int rowNum) throws SQLException {
        return new ViolationRecord(
                rs.getLong("id"),
                rs.getString("address"),
                rs.getString("address_key"),
                rs.getDate("violation_date").toLocalDate(),
                rs.getString("violation_code"),
                rs.getString("violation_status"),
                rs.getString("violation_description"),
                rs.getString("violation_inspector_comments")
        );
    }
}