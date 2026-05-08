package com.singleserver.simplewebapp.db;

import java.time.OffsetDateTime;

public record CommentRecord(
        Long id,
        String address,
        String addressKey,
        String author,
        String commentText,
        OffsetDateTime createdAt
) {
}