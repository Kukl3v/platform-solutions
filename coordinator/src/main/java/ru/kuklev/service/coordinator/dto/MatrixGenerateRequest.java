package ru.kuklev.service.coordinator.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record MatrixGenerateRequest(
        @Schema(description = "Количество строк", example = "2000")
        @NotNull(message = "Укажите количество строк")
        @Positive(message = "Количество строк должно быть положительным")
        @Max(value = 20_000, message = "Количество строк не может превышать {value}")
        Integer rows,
        @Schema(description = "Количество столбцов", example = "2000")
        @NotNull(message = "Укажите количество столбцов")
        @Positive(message = "Количество столбцов должно быть положительным")
        @Max(value = 20_000, message = "Количество столбцов не может превышать {value}")
        Integer columns,
        @Schema(description = "Нижняя граница диапазона, включительно", example = "0")
        @NotNull(message = "Укажите минимальное число")
        Integer minNum,
        @Schema(description = "Верхняя граница диапазона, включительно", example = "10000")
        @NotNull(message = "Укажите максимальное число")
        Integer maxNum) {

    @Schema(hidden = true)
    @AssertTrue(message = "Минимальное число должно быть меньше или равно максимальному")
    public boolean isValidRange() {
        return minNum == null || maxNum == null || minNum <= maxNum;
    }

    @Schema(hidden = true)
    @AssertTrue(message = "Матрица должна содержать не более 10 000 000 элементов")
    public boolean isValidSize() {
        return rows == null || columns == null || (long) rows * columns <= 10_000_000;
    }
}
