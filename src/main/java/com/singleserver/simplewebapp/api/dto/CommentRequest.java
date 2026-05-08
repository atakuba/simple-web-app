package com.singleserver.simplewebapp.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "Author is required")
        @Size(max = 120, message = "Author must be 120 characters or less")
        String author,

        @NotBlank(message = "Comment is required")
        @Size(max = 2000, message = "Comment must be 2000 characters or less")
        String comment
) {
}