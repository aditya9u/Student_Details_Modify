# Student Details Modify

Student Details Modify is a React and Spring Boot application for administering
student records and letting students maintain their own contact details and
photograph.

## Requirements

- Java 17 or newer
- Maven 3.6 or newer
- Node.js 20 or newer

## Google OAuth setup

Create a Google OAuth 2.0 web client and authorize this local redirect URI:
`http://localhost:5173/login/oauth2/code/google`. Set the following environment
variables before starting the backend:

```powershell
$env:GOOGLE_CLIENT_ID = "your-google-client-id"
$env:GOOGLE_CLIENT_SECRET = "your-google-client-secret"
$env:APP_AUTH_ADMIN_EMAIL = "admin-account@gmail.com"
$env:APP_AUTH_STUDENT_EMAIL = "student-account@gmail.com"
```

The admin and student account emails must be different. The example H2 student
record uses `student@example.com`; update its email in
`backend/src/main/resources/db/insert_student_details.sql` to match the normal
user's Google account before the first run. OAuth credentials and photo files
are kept outside source control.

The default Google callback is proxied through Vite at port 5173. If Vite uses
another port, update the Google OAuth authorized redirect URI and set both
`GOOGLE_REDIRECT_URI` and `APP_FRONTEND_URL` to that port.

## Run the backend

```powershell
cd backend
mvn spring-boot:run
```

The backend runs at `http://localhost:8080` and initializes an H2 in-memory
database from the SQL files in `backend/src/main/resources/db/`. Its setup
endpoint is `http://localhost:8080/api/health`. Database contents reset when
the application process stops.

## Run the frontend

In another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open the URL printed by Vite. In development, requests under `/api` are
forwarded to the Spring Boot backend, including the Google OAuth callback.

## Access rules

- **Admin:** can select and edit any student's roll number, name, contact
  email, domain, specialisation, CGPA, credits, graduation year, placement, and
  photograph.
- **Normal User:** can edit only their own name, contact email, and photograph.
  Their Google account remains linked by Google's immutable OIDC subject even
  if they update their contact email.
- Student photographs are decoded and re-encoded as PNG/JPEG files in
  `backend/data/student-photos/`; only the generated filename is stored in
  `students.photograph_path`. Replaced files are removed after the database
  update commits.
- Invalid values receive a 400 response, duplicate values a 409 response, and
  unauthenticated/unauthorized requests 401/403 responses. Images are limited
  to 5 MB.

The database contains a demo student and example dropdown options. H2 is
in-memory, so updates reset when the backend stops.

## Verify

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm run build
```
