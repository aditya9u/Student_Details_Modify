package com.academic.studentdetailsmodify.student.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminStudentUpdateRequest(
        @NotBlank @Size(max = 20) @Pattern(regexp = "[A-Za-z0-9-]+") String rollNumber,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 254) String email,
        @DecimalMin("0.00") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2) BigDecimal cgpa,
        @NotNull @Min(0) Integer totalCredits,
        @Min(1900) @Max(2100) Integer graduationYear,
        @NotNull @Min(1) Long domainId,
        @Min(1) Long specialisationId,
        @Min(1) Long placementId) {
}
