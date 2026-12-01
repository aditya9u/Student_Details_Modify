package com.academic.studentdetailsmodify.student.service;

import java.util.List;
import java.util.Locale;

import com.academic.studentdetailsmodify.auth.security.AppOidcUser;
import com.academic.studentdetailsmodify.common.ConflictException;
import com.academic.studentdetailsmodify.common.InvalidRequestException;
import com.academic.studentdetailsmodify.common.ResourceNotFoundException;
import com.academic.studentdetailsmodify.student.dto.AdminStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.DomainOption;
import com.academic.studentdetailsmodify.student.dto.PlacementOption;
import com.academic.studentdetailsmodify.student.dto.SelfStudentUpdateRequest;
import com.academic.studentdetailsmodify.student.dto.SpecialisationOption;
import com.academic.studentdetailsmodify.student.dto.StudentResponse;
import com.academic.studentdetailsmodify.student.entity.Domain;
import com.academic.studentdetailsmodify.student.entity.Placement;
import com.academic.studentdetailsmodify.student.entity.Specialisation;
import com.academic.studentdetailsmodify.student.entity.Student;
import com.academic.studentdetailsmodify.student.repository.DomainRepository;
import com.academic.studentdetailsmodify.student.repository.PlacementRepository;
import com.academic.studentdetailsmodify.student.repository.SpecialisationRepository;
import com.academic.studentdetailsmodify.student.repository.StudentRepository;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final DomainRepository domainRepository;
    private final SpecialisationRepository specialisationRepository;
    private final PlacementRepository placementRepository;
    private final PhotoStorageService photoStorageService;

    public StudentService(
            StudentRepository studentRepository,
            DomainRepository domainRepository,
            SpecialisationRepository specialisationRepository,
            PlacementRepository placementRepository,
            PhotoStorageService photoStorageService) {
        this.studentRepository = studentRepository;
        this.domainRepository = domainRepository;
        this.specialisationRepository = specialisationRepository;
        this.placementRepository = placementRepository;
        this.photoStorageService = photoStorageService;
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<StudentResponse> listStudents() {
        return studentRepository.findAll(Sort.by("lastName", "firstName"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<DomainOption> listDomains() {
        return domainRepository.findAll(Sort.by("program", "batch"))
                .stream()
                .map(domain -> new DomainOption(domain.getId(), domain.getProgram(), domain.getBatch()))
                .toList();
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<SpecialisationOption> listSpecialisations() {
        return specialisationRepository.findAll(Sort.by("name"))
                .stream()
                .map(item -> new SpecialisationOption(item.getId(), item.getCode(), item.getName()))
                .toList();
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public List<PlacementOption> listPlacements() {
        return placementRepository.findAll(Sort.by("id"))
                .stream()
                .map(placement -> new PlacementOption(placement.getId(), "Placement #" + placement.getId()))
                .toList();
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public StudentResponse getStudent(Long id, AppOidcUser user) {
        Student student = requireStudent(id);
        requireCanAccess(student, user);
        return toResponse(student);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public StudentResponse getMyStudent(AppOidcUser user) {
        return getStudent(requireStudentId(user), user);
    }

    public StudentResponse updateAdminStudent(Long id, AdminStudentUpdateRequest request, AppOidcUser user) {
        requireAdmin(user);
        Student student = requireStudent(id);
        String rollNumber = request.rollNumber().trim().toUpperCase(Locale.ROOT);
        String email = normalizeEmail(request.email());
        ensureUniqueStudentDetails(student, rollNumber, email);

        student.setRollNumber(rollNumber);
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setEmail(email);
        student.setCgpa(request.cgpa());
        student.setTotalCredits(request.totalCredits());
        student.setGraduationYear(request.graduationYear() == null ? null : request.graduationYear().shortValue());
        student.setDomain(domainRepository.findById(request.domainId())
                .orElseThrow(() -> new ResourceNotFoundException("The selected domain was not found.")));
        student.setSpecialisation(request.specialisationId() == null ? null
                : specialisationRepository.findById(request.specialisationId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "The selected specialisation was not found.")));
        student.setPlacement(request.placementId() == null ? null
                : placementRepository.findById(request.placementId())
                        .orElseThrow(() -> new ResourceNotFoundException("The selected placement was not found.")));
        return toResponse(studentRepository.save(student));
    }

    public StudentResponse updateMyStudent(SelfStudentUpdateRequest request, AppOidcUser user) {
        requireNormalUser(user);
        Student student = requireStudent(requireStudentId(user));
        String email = normalizeEmail(request.email());
        ensureUniqueStudentDetails(student, student.getRollNumber(), email);
        student.setFirstName(request.firstName().trim());
        student.setLastName(request.lastName().trim());
        student.setEmail(email);
        return toResponse(studentRepository.save(student));
    }

    public StudentResponse updatePhoto(Long id, MultipartFile photo, AppOidcUser user) {
        Student student = requireStudent(id);
        requireCanAccess(student, user);

        String previousPhoto = student.getPhotographPath();
        String newPhoto = photoStorageService.store(photo);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            photoStorageService.delete(newPhoto);
            throw new IllegalStateException("Photo updates require an active database transaction.");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                photoStorageService.delete(previousPhoto);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    photoStorageService.delete(newPhoto);
                }
            }
        });

        student.setPhotographPath(newPhoto);
        return toResponse(studentRepository.save(student));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public String getAccessiblePhotoPath(Long id, AppOidcUser user) {
        Student student = requireStudent(id);
        requireCanAccess(student, user);
        if (student.getPhotographPath() == null) {
            throw new ResourceNotFoundException("This student has no photograph.");
        }
        return student.getPhotographPath();
    }

    public Long findOrBindGoogleIdentity(String email, String googleSubject) {
        String normalizedEmail = normalizeEmail(email);
        Student linked = studentRepository.findByGoogleSubject(googleSubject).orElse(null);
        if (linked != null) {
            return linked.getId();
        }

        Student student = studentRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidRequestException(
                        "No student record is linked to this Google account. Contact an administrator."));
        if (student.getGoogleSubject() != null) {
            throw new InvalidRequestException(
                    "This student record is already linked to a different Google account.");
        }

        student.setGoogleSubject(googleSubject);
        try {
            return studentRepository.saveAndFlush(student).getId();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("This Google account could not be linked because it is already in use.");
        }
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public Long findLinkedGoogleIdentity(String googleSubject) {
        return studentRepository.findByGoogleSubject(googleSubject)
                .map(Student::getId)
                .orElse(null);
    }

    private Student requireStudent(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student record was not found."));
    }

    private void requireCanAccess(Student student, AppOidcUser user) {
        if (isAdmin(user)) {
            return;
        }
        requireNormalUser(user);
        if (!student.getId().equals(user.getStudentId())) {
            throw new AccessDeniedException("You can only access your own student record.");
        }
    }

    private void requireAdmin(AppOidcUser user) {
        if (!isAdmin(user)) {
            throw new AccessDeniedException("Only an administrator can update all student details.");
        }
    }

    private void requireNormalUser(AppOidcUser user) {
        if (user == null || user.getStudentId() == null
                || !user.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_STUDENT"))) {
            throw new AccessDeniedException("A linked student account is required.");
        }
    }

    private boolean isAdmin(AppOidcUser user) {
        return user != null && user.getAuthorities().contains(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    private Long requireStudentId(AppOidcUser user) {
        requireNormalUser(user);
        return user.getStudentId();
    }

    private void ensureUniqueStudentDetails(Student student, String rollNumber, String email) {
        if (studentRepository.existsByRollNumberAndIdNot(rollNumber, student.getId())) {
            throw new ConflictException("That roll number is already assigned to another student.");
        }
        if (studentRepository.existsByEmailIgnoreCaseAndIdNot(email, student.getId())) {
            throw new ConflictException("That contact email is already assigned to another student.");
        }
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private StudentResponse toResponse(Student student) {
        return new StudentResponse(
                student.getId(),
                student.getRollNumber(),
                student.getFirstName(),
                student.getLastName(),
                student.getEmail(),
                student.getPhotographPath() == null ? null : "/api/students/" + student.getId() + "/photo",
                student.getCgpa(),
                student.getTotalCredits(),
                student.getGraduationYear() == null ? null : student.getGraduationYear().intValue(),
                student.getDomain().getId(),
                student.getDomain().getProgram(),
                student.getSpecialisation() == null ? null : student.getSpecialisation().getId(),
                student.getSpecialisation() == null ? null : student.getSpecialisation().getName(),
                student.getPlacement() == null ? null : student.getPlacement().getId());
    }
}
