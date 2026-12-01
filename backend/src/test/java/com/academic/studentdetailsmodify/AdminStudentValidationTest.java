package com.academic.studentdetailsmodify;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;

import com.academic.studentdetailsmodify.student.dto.AdminStudentUpdateRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AdminStudentValidationTest {

    @Autowired
    private Validator validator;

    @Test
    void rejectsMalformedRollNumberEmailAndOutOfRangeCgpa() {
        AdminStudentUpdateRequest request = new AdminStudentUpdateRequest(
                "roll number with spaces", "First", "Last", "not-an-email",
                new java.math.BigDecimal("11.00"), -1, 2025, 1L, null, null);

        Set<String> invalidFields = validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertTrue(invalidFields.contains("rollNumber"));
        assertTrue(invalidFields.contains("email"));
        assertTrue(invalidFields.contains("cgpa"));
        assertTrue(invalidFields.contains("totalCredits"));
    }
}
