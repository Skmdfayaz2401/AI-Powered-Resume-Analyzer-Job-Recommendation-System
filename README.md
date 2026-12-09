# CareerFit — AI-Powered Resume Analyzer & Job Recommendation System

A full-stack web application built with **React.js**, **Java 21 / Spring Boot 3.5**, **Spring Security (JWT)**, **MySQL**, **Apache PDFBox**, and a configurable **LLM API** (OpenAI-compatible or Google Gemini) for PDF resume parsing, skill extraction, improvement feedback, and personalized job matching.

---

## Key Features

- **Authentication & Role-Based Security**: Registration, login, BCrypt password hashing, and stateless JWT authentication (`USER` and `ADMIN` roles).
- **PDF Resume Upload & Extraction**: Validates PDF signatures (`%PDF`), stores uploaded files securely on disk, and extracts text with **Apache PDFBox**.
- **AI Resume Analysis**: Sends extracted resume text to the configured LLM API to return an overall score (0–100), estimated experience level, executive summary, normalized technical skills, strengths, missing sections, and actionable improvement suggestions.
- **Job Listings & Personalized Matching**: Browse and filter active job postings, compute resume-to-job match scores combining skill overlap with AI semantic fit evaluation, and review matched vs. missing skills.
- **Candidate Profile Management**: Update career headline, target role, years of experience, location, contact details, and password.
- **Admin Dashboard**: View platform metrics, create/edit/activate/deactivate/delete job listings, and manage user roles and account status.

---

## Project Structure

```text
.
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── src/
│       ├── main/java/com/careerfit/
│       │   ├── config/          # SecurityConfig, RestClientConfig, LlmProperties, DataInitializer
│       │   ├── controller/      # AuthController, UserController, ResumeController, JobController, MatchController, AdminController
│       │   ├── dto/             # Request/Response records grouped by feature
│       │   ├── entity/          # User, Resume, ResumeAnalysis, Skill, Job, JobMatch
│       │   ├── exception/       # GlobalExceptionHandler & domain exceptions
│       │   ├── repository/      # Spring Data JPA repositories
│       │   ├── security/        # JwtTokenProvider, JwtAuthenticationFilter, UserPrincipal
│       │   └── service/         # Business logic, PdfTextExtractor, LlmClientService, MatchingService
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── db/schema.sql    # MySQL relational schema reference
│       └── test/java/com/careerfit/
└── frontend/
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/                 # Fetch client and domain API modules
        ├── components/          # AppLayout, ProtectedRoute, StatusBadge
        ├── context/             # AuthContext
        ├── pages/               # Login, Register, Dashboard, Resumes, ResumeDetail, Jobs, JobDetail, Recommendations, Profile, Admin
        └── styles/              # tokens.css, global.css, layout.css, components.css
```

---

## Prerequisites

- **Java**: JDK 21 (or JDK 17+)
- **Maven**: Included via Maven Wrapper (`backend/mvnw` / `backend/mvnw.cmd`)
- **Node.js & npm**: Node.js 18+ (tested on Node v24.14.0 / npm 11.9.0)
- **MySQL**: MySQL Server 8.0 running on `localhost:3306`

---

## Configuration

### 1. MySQL Database

Ensure MySQL 8.0 is running. By default, `backend/src/main/resources/application.yml` connects to `careerfit_db` (created automatically if it does not exist via `createDatabaseIfNotExist=true`, or you can execute `backend/src/main/resources/db/schema.sql`).

Set database credentials via environment variables before starting the backend:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
```

Optional overrides:
- `DB_URL` (default: `jdbc:mysql://localhost:3306/careerfit_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `JWT_SECRET` (minimum 32 characters for HMAC-SHA256)
- `UPLOAD_DIR` (default: `./uploads/resumes`)

### 2. AI / LLM API Configuration

Resume analysis requires a valid LLM API key. Supported providers:

**Option A: OpenAI or OpenAI-compatible API (default)**
```powershell
$env:LLM_PROVIDER = "openai"
$env:LLM_API_KEY = "sk-..."
$env:LLM_BASE_URL = "https://api.openai.com/v1"
$env:LLM_MODEL = "gpt-4o-mini"
```

**Option B: Google Gemini API**
```powershell
$env:LLM_PROVIDER = "gemini"
$env:LLM_API_KEY = "AIza..."
$env:LLM_BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
$env:LLM_MODEL = "gemini-2.0-flash"
```

---

## Running the Application

### Start the Backend

```powershell
cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd spring-boot:run
```

The API server runs on `http://localhost:8080`.

On first startup (when `app.seed.enabled=true`), `DataInitializer` seeds:
- **Admin account**: `admin@careerfit.local` / `Admin@12345` (override via `app.seed.admin-email` and `app.seed.admin-password`)
- **5 initial job postings** if the `jobs` table is empty.

### Start the Frontend

```powershell
cd frontend
npm install
npm run dev
```

The React UI runs on `http://localhost:5173` and proxies `/api/*` requests to `http://localhost:8080`.

---

## Running Tests & Production Build

### Backend Tests

```powershell
cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd test
```

### Frontend Production Build

```powershell
cd frontend
npm run build
```

---

## REST API Overview

| Area | Method & Endpoint | Access |
|---|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login` | Public |
| Profile | `GET /api/users/me`, `PUT /api/users/me`, `PUT /api/users/me/password` | Authenticated |
| Resumes | `POST /api/resumes/upload`, `POST /api/resumes/{id}/analyze`, `GET /api/resumes`, `GET /api/resumes/{id}`, `GET /api/resumes/{id}/file`, `DELETE /api/resumes/{id}` | Authenticated (owner) |
| Jobs | `GET /api/jobs`, `GET /api/jobs/{id}` | Public |
| Jobs (Admin) | `POST /api/jobs`, `PUT /api/jobs/{id}`, `PATCH /api/jobs/{id}/status`, `DELETE /api/jobs/{id}` | `ADMIN` |
| Matching | `POST /api/matches/resume/{resumeId}/compute`, `POST /api/matches/resume/{resumeId}/job/{jobId}`, `GET /api/matches/resume/{resumeId}` | Authenticated (owner) |
| Admin | `GET /api/admin/overview`, `PUT /api/admin/users/{id}` | `ADMIN` |
