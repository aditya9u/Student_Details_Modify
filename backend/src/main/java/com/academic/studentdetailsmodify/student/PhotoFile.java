package com.academic.studentdetailsmodify.student;

import org.springframework.core.io.Resource;

public record PhotoFile(Resource resource, String contentType) {
}
