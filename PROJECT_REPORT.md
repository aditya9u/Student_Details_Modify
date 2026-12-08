# Student Details Modify - Project Report

**Report date:** December 1, 2026  
**Repository:** [https://github.com/aditya9u/Student_Details_Modify](https://github.com/aditya9u/Student_Details_Modify)  
**Application type:** Full-stack student record management system

## 1. Executive Summary

Student Details Modify is a role-based web application for maintaining academic student records. It provides a React interface and a Spring Boot REST backend. Google OAuth 2.0 authenticates users, while application roles distinguish administrators from normal student users.

Administrators can manage all student fields and photographs. Normal users can view and update only their own name, contact email, and photograph. The implementation uses an H2 in-memory database for development and stores photographs in a local file directory rather than in the database.

## 2. Project Objectives

- Centralize student profile and academic information.
- Allow administrators to search and update student records.
- Restrict normal users to their own student profile.
- Authenticate users with Google OIDC.
- Store stable user identity independently of editable contact details.
- Validate student updates and prevent duplicate roll numbers or email addresses.
- Support photograph upload, preview, validation, and secure retrieval.

## 3. Technology Stack

| Area | Technology |
|---|---|
| Frontend | React 19, Vite 8 |
| Backend | Java 17, Spring Boot 4.2.0 |
| Web/API | Spring MVC, Spring Validation |
| Security | Spring Security, Google OAuth 2.0/OIDC |
| Persistence | Spring Data JPA, H2 in-memory database |
| Build tools | Maven, npm |
| Testing | JUnit 5, Spring Boot Test, MockMvc, Mockito |

## 4. System Architecture

The application follows a browser-to-REST architecture:

```text
React/Vite frontend
        |
        | HTTP, JSON, multipart photo uploads
        v
Spring Boot REST API
        |
        +-- Spring Security / Google OIDC
        +-- Student and authentication services
        +-- Spring Data JPA repositories
        +-- H2 in-memory database
        +-- Local photograph storage
```

In development, Vite serves the frontend on port 5173 and proxies API traffic to the Spring Boot backend on port 8080.

## 5. Key Features

### Authentication and authorization

- Google OAuth 2.0 sign-in.
- Separate Administrator and Student roles.
- Administrator email configured through `APP_AUTH_ADMIN_EMAIL`.
- Student Google identity linked by immutable OIDC subject.
- CSRF protection for state-changing frontend requests.
- Configurable OAuth credentials and redirect URI.

### Administrator capabilities

- List and search all student records.
- Edit roll number, name, contact email, domain, specialisation, CGPA, credits, graduation year, and placement.
- Upload or replace a student's photograph.
- View all student profile information exposed by the API.

### Normal user capabilities

- View their linked student record.
- Edit first name, last name, and contact email.
- Upload or replace their own photograph.
- Cannot edit administrative or academic fields belonging to the student record.

### Photograph handling

- PNG and JPEG image types are accepted.
- Maximum upload size is 5 MB.
- Images are decoded and re-encoded as PNG or JPEG.
- The database stores only the photograph file path or URI.
- Replaced photographs are removed after the database transaction commits.
- Photograph retrieval is restricted to authorized users.

## 6. Backend Components

Main backend packages:

- `auth/controller` - authentication endpoints.
- `auth/dto` - authentication response models.
- `auth/service` - Google OIDC user adaptation.
- `auth/security` - authenticated OIDC user implementation.
- `config` - OAuth client registration and security filter configuration.
- `controller` - application-level health endpoints.
- `dto` - shared application response models.
- `student/controller` - student REST endpoints.
- `student/dto` - student request and response models.
- `student/entity` - JPA entities.
- `student/repository` - Spring Data JPA repositories.
- `student/service` - student and photograph business services.
- `common` - API error handling and typed application exceptions.

The backend exposes health, authentication, student, lookup, and photograph endpoints under `/api`. Most student operations require authentication. The student list and full administrator update operations additionally require the `ADMIN` role.

### Major API groups

| Group | Examples |
|---|---|
| Health | `/api/health` |
| Authentication | `/api/auth/me`, `/api/auth/csrf`, `/api/auth/logout` |
| Student profile | `/api/students/me`, `/api/students/{id}` |
| Administrator/student updates | `PATCH /api/students/me`, `PUT /api/students/{id}` |
| Lookup options | `/api/domains`, `/api/specialisations`, `/api/placements` |
| Photographs | `GET/PUT /api/students/{id}/photo` |

## 7. Data Model

The primary entity is `students`, identified by a permanent `student_id`. `roll_number` is a mutable unique business key. A student belongs to a required domain and may also reference a specialisation and placement.

Key tables include:

- `students`
- `domains`
- `specialisations`
- `placements`
- `courses`
- `grades`
- `student_courses`
- `course_ta`
- `hostel`
- `student_bills`
- `student_payment`
- `alumni`
- `placement_student`

Database constraints enforce uniqueness and referential integrity, including unique roll numbers, contact emails, Google subjects, and supported student/course relationships. Existing records reference `student_id`, so changing a roll number or domain does not disrupt dependent ERP relationships.

The H2 database is initialized from:

1. `create_student_details.sql`
2. `alter_student_details.sql`
3. `insert_student_details.sql`

The database resets whenever the backend process stops.

## 8. Frontend Behavior

The React application provides:

- A Google sign-in screen.
- Role-aware navigation and account information.
- An administrator sidebar for selecting and searching records.
- A personal profile view for normal users.
- A photo preview and upload interface.
- A role-aware academic-details form.
- Validation, error, success, and loading states.
- CSRF token retrieval before state-changing API requests.

The frontend uses no external UI framework; its layout and styling are implemented in the project CSS.

## 9. Validation and Error Handling

The API reports structured errors for common cases:

- `400` for invalid request values.
- `401` for unauthenticated requests.
- `403` for insufficient permissions.
- `404` for missing resources.
- `409` for duplicate or conflicting values.

Examples of protected values include CGPA range, credit count, graduation year, required domain selection, unique roll number, and unique contact email.

## 10. Testing and Validation

Validation performed on December 1, 2026:

| Check | Result |
|---|---|
| Backend: `mvn test` | Passed |
| Backend tests | 17 total, 0 failures, 0 errors |
| Frontend: `npm run build` | Passed |
| Vite modules transformed | 16 |
| Production build output | Generated successfully |

The existing backend test suites cover administrator validation, health endpoints, student modification integration behavior, OAuth client registration, and OAuth startup configuration.

## 11. Setup and Running

### Prerequisites

- Java 17 or newer
- Maven 3.6 or newer
- Node.js 20 or newer
- A configured Google OAuth 2.0 web client

### Backend

```powershell
cd backend
mvn spring-boot:run
```

The backend is available at `http://localhost:8080`.

### Frontend

```powershell
cd frontend
npm install
npm run dev -- --port 5173 --strictPort
```

Open the Vite URL in the browser and sign in with a configured Google account.

## 12. Current Limitations

- The H2 database is in-memory and does not preserve changes across backend restarts.
- Google OAuth credentials must be supplied locally and must not be committed.
- The implementation is configured for local development ports.
- Photographs use the local filesystem rather than object storage.
- The full ERP concept contains more tables than the currently implemented student editor.
- No dedicated frontend test suite is currently present.
- Browser-level end-to-end testing was not included in the measured validation.

## 13. Security Considerations

- OAuth subjects, rather than mutable emails, are used to maintain student identity after the first binding.
- Student updates are role- and ownership-checked.
- API mutation endpoints protect their operations with authentication and CSRF handling.
- File type and upload size constraints reduce unsafe photograph uploads.
- Photograph retrieval verifies access to the target student record.
- Sensitive OAuth credential files should remain outside source control.

