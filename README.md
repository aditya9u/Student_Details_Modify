# Student Details Modify

Basic Spring Boot and React project setup.

## Requirements

- Java 17 or newer
- Maven 3.6 or newer
- Node.js 20 or newer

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
forwarded to the Spring Boot backend.

## Verify

```powershell
cd backend
mvn test
```

```powershell
cd frontend
npm run build
```
