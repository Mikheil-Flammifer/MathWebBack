package com.mathweb.homework;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HomeworkAnswer(
        @NotNull Long problemId,
        Long selectedOptionId,
        @Size(max = 200) String text) { }
