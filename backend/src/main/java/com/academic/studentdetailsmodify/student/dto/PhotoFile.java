package com.academic.studentdetailsmodify.student.dto;

import org.springframework.core.io.Resource;

public record PhotoFile(Resource resource, String contentType) {
}
