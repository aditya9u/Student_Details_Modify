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
`http://localhost:5173/login/oauth2/code/google`. Keep the downloaded Google
OAuth client JSON file named
`client_secret_98435145959-jvk87gbg95ikivrkj6aqg2rpjvskrjsq.apps.googleusercontent.com.json`
in this workspace or a parent folder. The backend reads the `client_id` and
`client_secret` from its `web` object at startup. If you move or rename the
file, set `GOOGLE_OAUTH_CREDENTIALS_FILE` to its path. Do not commit this file;
the project ignores `client_secret*.json`.

The following optional environment variables configure application roles:

```powershell
$env:APP_AUTH_ADMIN_EMAIL = "aditya9ujalambkar@gmail.com"
$env:APP_AUTH_STUDENT_EMAIL = "student-account@gmail.com"
```

For a Google OAuth app in **Testing** status, add both account emails above
under **Google Auth Platform > Audience > Test users** (or **OAuth consent
screen > Test users** in the older console). Until the student account is
listed there, Google blocks it before it can return to this application. If
the app is configured as **Internal**, both accounts must belong to its Google
Workspace organization; otherwise use an **External** audience and add them as
test users.

The default Admin account is `aditya9ujalambkar@gmail.com`. Add it as an OAuth
test user when the app is in Testing status. Set `APP_AUTH_ADMIN_EMAIL` if you
want a different Admin account.

The admin and student account emails must be different. The configured student
email must match the email in the demo H2 student record in
`backend/src/main/resources/db/insert_student_details.sql`. The default for
both is `youtocs@gmail.com`; update both if you use a different student
account. OAuth credentials and photo files are kept outside source control. Rotate the
OAuth client secret in Google Cloud if it has been exposed, then replace the
downloaded JSON file with the updated credentials.

The default Google callback is proxied through Vite at port 5173. Register the
exact callback URL shown in your Google OAuth client. Keep Vite on port 5173
with `npm run dev -- --port 5173 --strictPort`; if you intentionally use
another port, update the Google OAuth authorized redirect URI and set both
`GOOGLE_REDIRECT_URI` and `APP_FRONTEND_URL` to match.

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
