package com.example.taskmanager.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TaskDtoValidationTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        validatorFactory.close();
    }

    private TaskDto validDto() {
        return new TaskDto("タイトル", "説明", "TODO", "MEDIUM", LocalDate.of(2026, 3, 1));
    }

    private Set<ConstraintViolation<TaskDto>> validate(TaskDto dto) {
        return validator.validate(dto);
    }

    private void assertSingleViolation(TaskDto dto, String property, String message) {
        Set<ConstraintViolation<TaskDto>> violations = validate(dto);
        assertThat(violations).hasSize(1);
        ConstraintViolation<TaskDto> violation = violations.iterator().next();
        assertThat(violation.getPropertyPath().toString()).isEqualTo(property);
        assertThat(violation.getMessage()).isEqualTo(message);
    }

    @Test
    @DisplayName("全項目が正しい場合はエラーなし")
    void validDto_hasNoViolations() {
        assertThat(validate(validDto())).isEmpty();
    }

    @Test
    @DisplayName("説明と期限が未設定（null）でもエラーなし")
    void optionalFieldsNull_hasNoViolations() {
        TaskDto dto = new TaskDto("タイトル", null, "TODO", "MEDIUM", null);

        assertThat(validate(dto)).isEmpty();
    }

    @Test
    @DisplayName("title: nullの場合は必須エラー")
    void title_null_isInvalid() {
        TaskDto dto = validDto();
        dto.setTitle(null);

        assertSingleViolation(dto, "title", "タイトルは必須です");
    }

    @Test
    @DisplayName("title: 空文字の場合は必須エラー")
    void title_empty_isInvalid() {
        TaskDto dto = validDto();
        dto.setTitle("");

        assertSingleViolation(dto, "title", "タイトルは必須です");
    }

    @Test
    @DisplayName("title: 空白のみの場合は必須エラー")
    void title_blank_isInvalid() {
        TaskDto dto = validDto();
        dto.setTitle("   ");

        assertSingleViolation(dto, "title", "タイトルは必須です");
    }

    @Test
    @DisplayName("title: 200文字ちょうどはエラーなし")
    void title_200chars_isValid() {
        TaskDto dto = validDto();
        dto.setTitle("あ".repeat(200));

        assertThat(validate(dto)).isEmpty();
    }

    @Test
    @DisplayName("title: 201文字の場合は文字数超過エラー")
    void title_201chars_isInvalid() {
        TaskDto dto = validDto();
        dto.setTitle("あ".repeat(201));

        assertSingleViolation(dto, "title", "タイトルは200文字以内で入力してください");
    }

    @Test
    @DisplayName("description: 5000文字ちょうどはエラーなし")
    void description_5000chars_isValid() {
        TaskDto dto = validDto();
        dto.setDescription("あ".repeat(5000));

        assertThat(validate(dto)).isEmpty();
    }

    @Test
    @DisplayName("description: 5001文字の場合は文字数超過エラー")
    void description_5001chars_isInvalid() {
        TaskDto dto = validDto();
        dto.setDescription("あ".repeat(5001));

        assertSingleViolation(dto, "description", "説明は5000文字以内で入力してください");
    }

    @Test
    @DisplayName("status: nullの場合は必須エラー")
    void status_null_isInvalid() {
        TaskDto dto = validDto();
        dto.setStatus(null);

        assertSingleViolation(dto, "status", "ステータスは必須です");
    }

    @Test
    @DisplayName("status: 空文字の場合は必須エラー")
    void status_empty_isInvalid() {
        TaskDto dto = validDto();
        dto.setStatus("");

        assertSingleViolation(dto, "status", "ステータスは必須です");
    }

    @Test
    @DisplayName("priority: nullの場合は必須エラー")
    void priority_null_isInvalid() {
        TaskDto dto = validDto();
        dto.setPriority(null);

        assertSingleViolation(dto, "priority", "優先度は必須です");
    }

    @Test
    @DisplayName("priority: 空文字の場合は必須エラー")
    void priority_empty_isInvalid() {
        TaskDto dto = validDto();
        dto.setPriority("");

        assertSingleViolation(dto, "priority", "優先度は必須です");
    }

    @Test
    @DisplayName("複数項目が不正な場合は項目ごとにエラーが報告される")
    void multipleInvalidFields_reportsEachField() {
        TaskDto dto = new TaskDto("", null, "", "", null);

        Set<ConstraintViolation<TaskDto>> violations = validate(dto);

        assertThat(violations)
                .extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("title", "status", "priority");
    }
}
