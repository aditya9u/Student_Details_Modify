package com.academic.studentdetailsmodify.student.dto;

import java.math.BigDecimal;

public record StudentResponse(
        Long id,
        String rollNumber,
        String firstName,
        String lastName,
        String email,
        String photographUrl,
        BigDecimal cgpa,
        Integer totalCredits,
        Integer graduationYear,
        Long domainId,
        String domain,
        Long specialisationId,
        String specialisation,
        Long placementId) {
}
