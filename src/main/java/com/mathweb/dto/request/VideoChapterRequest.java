package com.mathweb.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record VideoChapterRequest(
        @NotBlank @Size(max = 255) String title,
        @NotNull @PositiveOrZero Long startSeconds) {}
