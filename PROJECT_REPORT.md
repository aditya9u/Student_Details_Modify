# Student Details Modify - Project Report

**Report date:** December 8, 2026  
**Project:** Full-stack student record management system  
**GitHub repository:** [https://github.com/aditya9u/Student_Details_Modify](https://github.com/aditya9u/Student_Details_Modify)

## 1. Introduction and Problem Statement

Student Details Modify is a web application developed to manage student academic and profile information through a single role-aware interface. It combines a React frontend with a Spring Boot REST API, Google OpenID Connect (OIDC) sign-in, and a relational H2 database.

Student records often contain personal, academic, and placement information that must be kept accurate while access is limited to authorized people. The project addresses this by giving administrators controlled access to manage student records and allowing a student to view and update only their own permitted profile fields.

## 2. Objectives and Implemented Features

- Authenticate users through Google OAuth 2.0 and OpenID Connect.
- Assign administrator or student access based on configured account identity and linked student records.
- Let administrators search, view, and update student academic and contact information.
- Let students view their linked record and edit their own name, contact email, and photograph.
- Validate updates, reject conflicting unique values, and protect records with role and ownership checks.
- Upload, validate, store, and serve student photographs separately from database records.
- Return consistent JSON errors for API failures.

## 3. Application Modules

| Module | Responsibility |
|---|---|
| React user interface | Google sign-in screen; role-aware student and administrator views; record search and editing; photo preview and upload; loading, validation, and error states. |
| API client | Centralized `fetch` calls, session cookies, CSRF-token retrieval for mutations, JSON parsing, and consistent error extraction. |
| Authentication and security | Google OIDC login, verified-email checks, Google subject binding, role assignment, session security, CSRF protection, and authorization. |
| Student REST API | Student profile, administrator update, self-update, lookup, and photograph endpoints. |
| Student services | Student lookup and update rules, ownership checks, validation coordination, and transactional operations. |
| Repositories and entities | Spring Data JPA persistence for `Student`, `Domain`, `Specialisation`, and `Placement`. |
| Photograph storage | Image type and size validation, image processing, local filesystem storage, and access-controlled retrieval. |
| Common API error handling | Converts validation, access, missing-resource, conflict, and storage exceptions to structured responses. |
| Database initialization | SQL scripts create, alter, and seed the H2 schema, including ERP-support tables. |

## 4. Technologies and Architecture

| Area | Technologies |
|---|---|
| Frontend | React 19, Vite 8, JavaScript, CSS |
| Backend | Java 17, Spring Boot 4.2.0, Spring MVC |
| Security | Spring Security, Google OAuth 2.0 / OpenID Connect |
| Data | Spring Data JPA, Hibernate, H2 |
| Validation and testing | Jakarta Bean Validation, JUnit 5, Spring Boot Test, MockMvc, Mockito |
| Build tools | Maven, npm |

The browser sends HTTP requests to the Spring Boot API. The frontend and backend are separate during local development: Vite serves the UI on port 5173 and proxies API requests to the backend on port 8080. The backend separates controller, service, repository, DTO, and entity responsibilities. Student photographs are stored on the local filesystem; the database keeps their paths.

```text
React UI -> API client -> Spring MVC controllers -> services -> JPA repositories -> H2
                                      +-- Spring Security / Google OIDC
                                      \-- Photograph service -> local files
```

## 5. OAuth Login Flow

1. The user selects **Continue with Google**. The browser starts the Spring Security authorization flow at `/oauth2/authorization/google`.
2. Spring Security redirects the browser to Google for authentication and OIDC authorization.
3. Google returns the authorization result to the backend callback. Spring Security validates the OIDC response and loads the user's verified identity.
4. `GoogleOidcUserService` requires a verified email address and uses the immutable Google subject (`sub`) to find an already-linked student identity.
5. If not previously linked, the configured administrator email receives the `ADMIN` role. A configured student email can be matched and bound to its student record; other accounts are rejected. The admin and student account settings must be distinct.
6. On success, the application creates the authenticated user principal and redirects the browser to the frontend. On failure, it redirects with `?login=failed`.
7. The frontend uses the authenticated session cookie for API requests. `/api/auth/me` returns the current user's email, role, and linked student ID.

```text
Browser -> Spring Security -> Google OIDC -> OIDC user validation and role mapping
   ^                                              v
   +-------- frontend redirect <- authenticated session
                         +----> role-protected API calls
```

OAuth client credentials are supplied through local configuration and are not included in the repository. The local API-evidence capture used a test profile without real Google credentials. The authenticated administrator and student screenshots below were supplied by the user, not captured during that local run.

## 6. API Abstraction and Contracts

### API abstraction

The frontend centralizes network behavior in an API helper rather than repeating raw `fetch` handling in each screen. It includes browser credentials, requests a CSRF token before state-changing operations, sends that token in `X-XSRF-TOKEN`, selects JSON content handling where appropriate, and handles empty `204` responses, JSON and problem-JSON bodies, field errors, and unsuccessful HTTP statuses.

On the backend, controllers define HTTP routes and DTO contracts; services enforce business and ownership rules; repositories perform persistence; entities represent the mapped database model. Request validation occurs before service updates, keeping HTTP concerns separate from data-access logic.

### Representative API contracts

| Method and path | Access | Contract / purpose |
|---|---|---|
| `GET /api/health` | Public | Health probe; returns `200` and `{"status":"ok"}`. |
| `GET /api/auth/csrf` | Public | Returns a CSRF token used for subsequent mutations. |
| `GET /api/auth/me` | Authenticated | Returns the signed-in email, role, and student ID when linked. |
| `GET /api/students` | Administrator | Returns student records for the administrator view. |
| `GET /api/students/me` | Authenticated student | Returns the signed-in user's linked student record. |
| `PATCH /api/students/me` | Authenticated student | Accepts a validated self-update DTO for permitted profile fields. |
| `GET /api/students/{id}` | Authenticated and authorized | Returns a record only when the caller has access to that student. |
| `PUT /api/students/{id}` | Administrator | Accepts a validated administrator update DTO for a full student update. |
| `PUT /api/students/{id}/photo` | Authenticated and authorized | Accepts multipart form data with a `photo` part; returns the updated student response. |
| `GET /api/students/{id}/photo` | Authenticated and authorized | Returns the image with its media type; response is marked `no-store` and `nosniff`. |
| `POST /api/auth/logout` | Authenticated, CSRF protected | Ends the application session and returns `204`. |

All `/api/**` routes require authentication except the health and CSRF routes. Administrator-only operations also enforce the `ADMIN` role. Students are restricted to their own record by service-level ownership checks.

### Error response contract

API and security errors use a consistent JSON shape:

```json
{
  "code": "validation_error",
  "message": "Review the highlighted fields.",
  "fieldErrors": {
    "email": "must be a well-formed email address"
  }
}
```

`fieldErrors` can be empty when an error is not associated with individual input fields. Actual live health and unauthorized response bodies are shown in Section 10.

## 7. Exception Handling

`ApiExceptionHandler` centralizes application exceptions and returns `ApiError` responses. Spring Security separately produces JSON responses for unauthenticated and forbidden requests.

| Condition | HTTP status | Response code / behavior |
|---|---:|---|
| Invalid DTO fields or request parameters | 400 | `validation_error`, with field messages when available. |
| Missing or malformed request body | 400 | `invalid_request`. |
| Missing student or resource | 404 | `not_found`. |
| Duplicate or conflicting data / database constraint | 409 | `conflict`. |
| Invalid application request | 400 | `invalid_request`. |
| Unauthenticated API request | 401 | `unauthorized`; asks the user to sign in. |
| Insufficient role or access | 403 | `forbidden`. |
| Photograph exceeds the upload limit | 413 | `file_too_large`; reports the 5 MB limit. |
| Photograph storage failure | 500 | `photo_storage_error`; logs the server-side exception and returns a safe message. |

## 8. Database Design and Database Report

The project uses an H2 relational database initialized by SQL scripts. Four tables are mapped to JPA entities: `students`, `domains`, `specialisations`, and `placements`. The schema also defines ten SQL-only ERP tables (`courses`, `grades`, `bills`, `student_courses`, `course_ta`, `hostel`, `student_bills`, `student_payment`, `alumni`, and `placement_student`) for related academic, billing, accommodation, alumni, and placement data.

The `students` table uses a stable primary key. Roll number, email, and Google subject are unique identifiers or bindings; foreign keys connect a student to a required domain and optional specialisation and placement. SQL scripts are authoritative for schema creation, alteration, and seed data. Hibernate validates the entity mappings; no Flyway or Liquibase migration tool is configured. The default database is in-memory and resets when the backend stops. Photographs are stored as files rather than database binary data.

### Database ER diagram

![Entity-relationship diagram of the student records and SQL-defined ERP tables](docs/screenshots/database-er-diagram.png)

The diagram distinguishes the four JPA-mapped entities from SQL-defined tables. Association tables preserve their own foreign keys and attributes. The full database report contains the entity details, table ownership, repository methods, configuration, caching assessment, data boundaries, and sensitivity classification:

- [Full database report (Markdown)](.github/modernize/assessment/engines/facts/data-architecture.md)
- [Full database report (A4 PDF)](data-architecture.pdf)

## 9. Application and API Evidence

This section includes authenticated application screenshots supplied by the user, the sign-in screen captured from the local application, and API responses captured during local test-profile verification. Email addresses and student ID/roll identifiers are redacted in the report copies of the supplied screenshots; the original attachments were not changed.

### Administrator workspace

![Administrator view of student search and record editing](docs/screenshots/admin-dashboard.png)

User-provided screenshot of the administrator workspace, including the student list, search control, and record editor. Account email and student identifiers are hidden in this report copy.

### Student profile

![Student view of the personal profile and photograph controls](docs/screenshots/student-profile.png)

User-provided screenshot of the student profile view and photograph controls. Account email and student identifiers are hidden in this report copy.

### Application sign-in screen

![Student Details Modify Google sign-in screen](docs/screenshots/app-login.png)

The sign-in screen is live application UI. The authenticated views above were supplied by the user and were not captured during the local test-profile run.

### Health API response - HTTP 200

![Live health endpoint JSON response](docs/screenshots/api-health.png)

```json
{"status":"ok"}
```

### Unauthorized API response - HTTP 401

![Live unauthorized student API JSON response](docs/screenshots/api-unauthorized.png)

```json
{"code":"unauthorized","message":"Sign in with Google to continue.","fieldErrors":{}}
```

The unauthorized response demonstrates the JSON contract returned when a protected student endpoint is requested without an authenticated session.

## 10. Verification

The following automated checks were previously completed on December 1, 2026:

| Check | Result |
|---|---|
| Backend `mvn test` | Passed |
| Backend test suites | 17 tests; 0 failures and 0 errors |
| Frontend `npm run build` | Passed |

For the screenshots in this revision, the running test-profile application returned HTTP `200` from `/api/health` and HTTP `401` with the expected structured error from an unauthenticated `/api/students` request. These are live runtime checks, not a new execution of the full automated test suite.

## 11. Running the Project

### Prerequisites

- Java 17 or newer
- Maven 3.6 or newer
- Node.js 20 or newer
- A Google OAuth 2.0 web client configured for local development

### Backend

```powershell
cd backend
mvn spring-boot:run
```

The backend listens on `http://localhost:8080`.

### Frontend

```powershell
cd frontend
npm install
npm run dev -- --port 5173 --strictPort
```

Open the Vite URL and sign in with a Google account configured for the application.

## 12. Known Limitations

- The H2 database is in-memory and does not preserve changes across backend restarts.
- Google OAuth credentials must be configured locally and must not be committed.
- Photograph files use local filesystem storage.
- Ten SQL-defined ERP tables do not yet have JPA entity and repository implementations.
- A dedicated frontend automated test suite and browser end-to-end suite were not part of the validation reported above.
- The authenticated screenshots in this report were supplied by the user; account email and student identifiers are redacted in the report copies.
- Capturing authenticated screens from a local run requires working Google OAuth credentials.

## Appendix: Full Database Architecture Report

The complete database architecture report is included as an appendix in the PDF edition and is also available separately in [Markdown](.github/modernize/assessment/engines/facts/data-architecture.md) and [A4 PDF](data-architecture.pdf).
