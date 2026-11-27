package com.academic.studentdetailsmodify.auth;

public record AuthResponse(String email, String role, Long studentId) {
}
