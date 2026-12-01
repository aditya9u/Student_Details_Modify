package com.academic.studentdetailsmodify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import com.academic.studentdetailsmodify.auth.security.AppOidcUser;
import com.academic.studentdetailsmodify.common.ConflictException;
import com.academic.studentdetailsmodify.common.InvalidRequestException;
import com.academic.studentdetailsmodify.student.dto.AdminStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.PhotoFile;
import com.academic.studentdetailsmodify.student.dto.SelfStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.StudentResponse;
import com.academic.studentdetailsmodify.student.service.PhotoStorageService;
import com.academic.studentdetailsmodify.student.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class StudentModificationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StudentService studentService;

    @Autowired
    private PhotoStorageService photoStorageService;

    private Long sampleStudentId;
    private Long domainId;
    private Long specialisationId;

    @BeforeEach
    void resetDemoStudent() {
        sampleStudentId = jdbcTemplate.queryForObject("SELECT MIN(student_id) FROM students", Long.class);
        domainId = jdbcTemplate.queryForObject(
                "SELECT domain_id FROM domains WHERE program = 'iM.Tech CSE' AND batch IS NULL", Long.class);
        specialisationId = jdbcTemplate.queryForObject(
                "SELECT specialisation_id FROM specialisations WHERE code = 'THEORY_SYSTEMS'", Long.class);
        String oldPhoto = jdbcTemplate.queryForObject(
                "SELECT COALESCE(photograph_path, '') FROM students WHERE student_id = ?",
                String.class, sampleStudentId);
        if (!oldPhoto.isEmpty()) {
            photoStorageService.delete(oldPhoto);
            jdbcTemplate.update("UPDATE students SET photograph_path = NULL WHERE student_id = ?", sampleStudentId);
        }
        jdbcTemplate.update(
                "UPDATE students SET roll_number = 'IMT20S0001', first_name = 'Demo', last_name = 'Student', "
                        + "email = 'student@example.com', google_subject = NULL, photograph_path = NULL, "
                        + "cgpa = 8.50, total_credits = 24, graduation_year = 2025, domain_id = ?, "
                        + "specialisation_id = ?, placement_id = NULL WHERE student_id = ?",
                domainId, specialisationId, sampleStudentId);
    }

    @Test
    void administratorUpdatePersistsAcademicFieldsAndKeepsStudentIdentityStable() {
        Long otherDomainId = jdbcTemplate.queryForObject(
                "SELECT domain_id FROM domains WHERE program = 'M.Tech ECE' AND batch IS NULL", Long.class);
        Long otherSpecialisationId = jdbcTemplate.queryForObject(
                "SELECT specialisation_id FROM specialisations WHERE code = 'DATA_SCIENCE'", Long.class);
        AdminStudentUpdateRequest update = new AdminStudentUpdateRequest(
                "imt20s-new01", "Updated", "Record", "student@example.com",
                new BigDecimal("9.25"), 128, 2027, otherDomainId, otherSpecialisationId, null);

        StudentResponse response = studentService.updateAdminStudent(
                sampleStudentId, update, user("ADMIN", null));

        assertEquals(sampleStudentId, response.id());
        assertEquals("IMT20S-NEW01", response.rollNumber());
        assertEquals("M.Tech ECE", response.domain());
        assertEquals("Data Science", response.specialisation());
        assertEquals(9.25, response.cgpa().doubleValue());
        assertEquals("Updated", jdbcTemplate.queryForObject(
                "SELECT first_name FROM students WHERE student_id = ?", String.class, sampleStudentId));
        assertEquals(otherDomainId, jdbcTemplate.queryForObject(
                "SELECT domain_id FROM students WHERE student_id = ?", Long.class, sampleStudentId));
    }

    @Test
    void changingStudentDetailsKeepsEveryDependentForeignKeyAttached() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String courseCode = "TST" + suffix;
        String billDescription = "Integration test bill " + suffix;
        try {
            jdbcTemplate.update("INSERT INTO courses (course_code, name) VALUES (?, ?)", courseCode, "Test course");
            Long courseId = jdbcTemplate.queryForObject(
                    "SELECT course_id FROM courses WHERE course_code = ?", Long.class, courseCode);
            jdbcTemplate.update(
                    "INSERT INTO student_courses (student_id, course_id) VALUES (?, ?)", sampleStudentId, courseId);
            jdbcTemplate.update("INSERT INTO course_ta (course_id, student_id) VALUES (?, ?)", courseId,
                    sampleStudentId);
            jdbcTemplate.update(
                    "INSERT INTO hostel (name, room_number, student_id) VALUES (?, ?, ?)",
                    "Test hostel", "T-" + suffix, sampleStudentId);

            jdbcTemplate.update(
                    "INSERT INTO bills (description, amount) VALUES (?, ?)", billDescription, BigDecimal.TEN);
            Long billId = jdbcTemplate.queryForObject(
                    "SELECT id FROM bills WHERE description = ?", Long.class, billDescription);
            jdbcTemplate.update("INSERT INTO student_bills (student_id, bill_id) VALUES (?, ?)",
                    sampleStudentId, billId);
            jdbcTemplate.update(
                    "INSERT INTO student_payment (student_id, description, amount, bill_id) VALUES (?, ?, ?, ?)",
                    sampleStudentId, "Test payment", BigDecimal.ONE, billId);
            jdbcTemplate.update("INSERT INTO alumni (email, student_id) VALUES (?, ?)",
                    "alumni-" + suffix + "@example.com", sampleStudentId);

            jdbcTemplate.update("INSERT INTO placements DEFAULT VALUES");
            Long placementId = jdbcTemplate.queryForObject(
                    "SELECT MAX(id) FROM placements", Long.class);
            jdbcTemplate.update("INSERT INTO placement_student (placement_id, student_id) VALUES (?, ?)",
                    placementId, sampleStudentId);

            AdminStudentUpdateRequest update = new AdminStudentUpdateRequest(
                    "UPDATED" + suffix, "Changed", "Details", "student@example.com",
                    new BigDecimal("8.75"), 96, 2028, domainId, specialisationId, null);
            studentService.updateAdminStudent(sampleStudentId, update, user("ADMIN", null));

            for (String table : List.of(
                    "student_courses", "course_ta", "hostel", "student_bills",
                    "student_payment", "alumni", "placement_student")) {
                assertEquals(1, jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM " + table + " WHERE student_id = ?",
                        Integer.class, sampleStudentId), table);
            }
        } finally {
            List<Long> createdPlacementIds = jdbcTemplate.queryForList(
                    "SELECT placement_id FROM placement_student WHERE student_id = ?", Long.class, sampleStudentId);
            jdbcTemplate.update("DELETE FROM placement_student WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM student_payment WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM student_bills WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM student_courses WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM course_ta WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM hostel WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM alumni WHERE student_id = ?", sampleStudentId);
            jdbcTemplate.update("DELETE FROM bills WHERE description = ?", billDescription);
            jdbcTemplate.update("DELETE FROM courses WHERE course_code = ?", courseCode);
            createdPlacementIds.forEach(id -> jdbcTemplate.update("DELETE FROM placements WHERE id = ?", id));
        }
    }

    @Test
    void normalUserCanUpdateContactDetailsButCannotChangeAcademicFields() {
        studentService.updateMyStudent(
                new SelfStudentUpdateRequest("New", "Name", "new-contact@example.com"),
                user("STUDENT", sampleStudentId));

        assertEquals("new-contact@example.com", jdbcTemplate.queryForObject(
                "SELECT email FROM students WHERE student_id = ?", String.class, sampleStudentId));
        assertEquals("IMT20S0001", jdbcTemplate.queryForObject(
                "SELECT roll_number FROM students WHERE student_id = ?", String.class, sampleStudentId));
        assertEquals(domainId, jdbcTemplate.queryForObject(
                "SELECT domain_id FROM students WHERE student_id = ?", Long.class, sampleStudentId));
        assertEquals(new BigDecimal("8.50"), jdbcTemplate.queryForObject(
                "SELECT cgpa FROM students WHERE student_id = ?", BigDecimal.class, sampleStudentId));
    }

    @Test
    void normalUserCanReadOwnRecordWithDomainDetails() {
        StudentResponse response = studentService.getMyStudent(user("STUDENT", sampleStudentId));

        assertEquals(sampleStudentId, response.id());
        assertEquals(domainId, response.domainId());
        assertEquals("iM.Tech CSE", response.domain());
    }

    @Test
    void studentListLoadsDomainDetailsForResponseMapping() {
        List<StudentResponse> responses = studentService.listStudents();

        assertEquals(1, responses.size());
        assertEquals(domainId, responses.get(0).domainId());
        assertEquals("iM.Tech CSE", responses.get(0).domain());
    }

    @Test
    void googleIdentityRemainsStableWhenContactEmailChanges() {
        String googleSubject = "google-sub-" + UUID.randomUUID();
        assertEquals(sampleStudentId, studentService.findOrBindGoogleIdentity("student@example.com", googleSubject));

        studentService.updateMyStudent(
                new SelfStudentUpdateRequest("Demo", "Student", "changed-contact@example.com"),
                user("STUDENT", sampleStudentId));

        assertEquals(sampleStudentId, studentService.findLinkedGoogleIdentity(googleSubject));
        assertThrows(InvalidRequestException.class,
                () -> studentService.findOrBindGoogleIdentity("changed-contact@example.com", "different-subject"));
    }

    @Test
    void normalUserCannotReadAnotherStudentsRecord() {
        Long otherStudentId = insertOtherStudent();
        try {
            assertThrows(AccessDeniedException.class,
                    () -> studentService.getStudent(otherStudentId, user("STUDENT", sampleStudentId)));
        } finally {
            jdbcTemplate.update("DELETE FROM students WHERE student_id = ?", otherStudentId);
        }
    }

    @Test
    void normalUserCannotUpdateAdminOnlyFields() {
        AdminStudentUpdateRequest update = new AdminStudentUpdateRequest(
                "BLOCKED0001", "Demo", "Student", "student@example.com",
                new BigDecimal("8.50"), 24, 2025, domainId, specialisationId, null);

        assertThrows(AccessDeniedException.class,
                () -> studentService.updateAdminStudent(sampleStudentId, update, user("STUDENT", sampleStudentId)));
    }

    @Test
    void duplicateRollNumberIsReportedAsConflict() {
        Long otherStudentId = insertOtherStudent();
        try {
            AdminStudentUpdateRequest update = new AdminStudentUpdateRequest(
                    "OTHER00001", "Demo", "Student", "student@example.com",
                    new BigDecimal("8.50"), 24, 2025, domainId, specialisationId, null);
            assertThrows(ConflictException.class,
                    () -> studentService.updateAdminStudent(sampleStudentId, update, user("ADMIN", null)));
        } finally {
            jdbcTemplate.update("DELETE FROM students WHERE student_id = ?", otherStudentId);
        }
    }

    @Test
    void photographIsValidatedAndSavedAsAFilePath() throws Exception {
        ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB), "png", imageBytes);
        MockMultipartFile photo = new MockMultipartFile(
                "photo", "portrait.png", "image/png", imageBytes.toByteArray());

        StudentResponse response = studentService.updatePhoto(
                sampleStudentId, photo, user("STUDENT", sampleStudentId));

        String storedPath = jdbcTemplate.queryForObject(
                "SELECT photograph_path FROM students WHERE student_id = ?", String.class, sampleStudentId);
        assertNotNull(response.photographUrl());
        assertTrue(storedPath.endsWith(".png"));
        assertTrue(storedPath.length() < 64);
        PhotoFile savedPhoto = photoStorageService.load(storedPath);
        assertTrue(savedPhoto.resource().exists());
        assertEquals("image/png", savedPhoto.contentType());
        assertThrows(InvalidRequestException.class, () -> studentService.updatePhoto(
                sampleStudentId,
                new MockMultipartFile("photo", "bad.png", "image/png", "not an image".getBytes()),
                user("STUDENT", sampleStudentId)));
        assertEquals(storedPath, jdbcTemplate.queryForObject(
                "SELECT photograph_path FROM students WHERE student_id = ?", String.class, sampleStudentId));
    }

    private Long insertOtherStudent() {
        String email = "other-" + UUID.randomUUID() + "@example.com";
        jdbcTemplate.update(
                "INSERT INTO students (roll_number, first_name, last_name, email, total_credits, domain_id) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                "OTHER00001", "Other", "Student", email, 0, domainId);
        return jdbcTemplate.queryForObject(
                "SELECT student_id FROM students WHERE email = ?", Long.class, email);
    }

    private AppOidcUser user(String role, Long studentId) {
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
        Instant now = Instant.now();
        OidcIdToken token = new OidcIdToken(
                "test-token", now, now.plusSeconds(600),
                Map.of("sub", "test-" + role.toLowerCase(), "email", "student@example.com"));
        DefaultOidcUser delegate = new DefaultOidcUser(authorities, token, "sub");
        return new AppOidcUser(authorities, delegate, studentId);
    }
}
