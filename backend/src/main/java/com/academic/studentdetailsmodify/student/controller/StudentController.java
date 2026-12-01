package com.academic.studentdetailsmodify.student.controller;

import java.util.List;

import com.academic.studentdetailsmodify.auth.security.AppOidcUser;
import com.academic.studentdetailsmodify.student.dto.AdminStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.DomainOption;
import com.academic.studentdetailsmodify.student.dto.PhotoFile;
import com.academic.studentdetailsmodify.student.dto.PlacementOption;
import com.academic.studentdetailsmodify.student.dto.SelfStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.SpecialisationOption;
import com.academic.studentdetailsmodify.student.dto.StudentResponse;
import com.academic.studentdetailsmodify.student.service.PhotoStorageService;
import com.academic.studentdetailsmodify.student.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class StudentController {

    private final StudentService studentService;
    private final PhotoStorageService photoStorageService;

    public StudentController(StudentService studentService, PhotoStorageService photoStorageService) {
        this.studentService = studentService;
        this.photoStorageService = photoStorageService;
    }

    @GetMapping("/domains")
    public List<DomainOption> domains() {
        return studentService.listDomains();
    }

    @GetMapping("/specialisations")
    public List<SpecialisationOption> specialisations() {
        return studentService.listSpecialisations();
    }

    @GetMapping("/placements")
    public List<PlacementOption> placements() {
        return studentService.listPlacements();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/students")
    public List<StudentResponse> students() {
        return studentService.listStudents();
    }

    @GetMapping("/students/me")
    public StudentResponse myStudent(@AuthenticationPrincipal AppOidcUser user) {
        return studentService.getMyStudent(user);
    }

    @PatchMapping("/students/me")
    public StudentResponse updateMyStudent(
            @Valid @RequestBody SelfStudentUpdateRequest request,
            @AuthenticationPrincipal AppOidcUser user) {
        return studentService.updateMyStudent(request, user);
    }

    @GetMapping("/students/{id}")
    public StudentResponse student(
            @PathVariable Long id,
            @AuthenticationPrincipal AppOidcUser user) {
        return studentService.getStudent(id, user);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/students/{id}")
    public StudentResponse updateStudent(
            @PathVariable Long id,
            @Valid @RequestBody AdminStudentUpdateRequest request,
            @AuthenticationPrincipal AppOidcUser user) {
        return studentService.updateAdminStudent(id, request, user);
    }

    @PutMapping(value = "/students/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public StudentResponse updatePhoto(
            @PathVariable Long id,
            @RequestPart("photo") MultipartFile photo,
            @AuthenticationPrincipal AppOidcUser user) {
        return studentService.updatePhoto(id, photo, user);
    }

    @GetMapping("/students/{id}/photo")
    public ResponseEntity<Resource> photo(
            @PathVariable Long id,
            @AuthenticationPrincipal AppOidcUser user) {
        String path = studentService.getAccessiblePhotoPath(id, user);
        PhotoFile photo = photoStorageService.load(path);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(photo.contentType()))
                .body(photo.resource());
    }
}
