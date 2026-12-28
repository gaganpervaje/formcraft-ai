# FormCraft AI — AI-Powered Form Builder & Analytics

A full-stack form creation, Canva-style visual customization, response collection, and analytics platform built with **Angular 19** (standalone components + Tailwind CSS + Chart.js), **Spring Boot 3.4** (Java 17+ / Spring Data JPA), **MySQL 8**, and **Google Gemini API**.

---

## Key Features

- **AI Form Generator (`POST /api/ai/generate-form`)**: Uses a few-shot instructed Gemini system prompt with strict JSON schema output to turn plain-English prompts (e.g., *"College hackathon registration form"*) into structured questions (`SHORT_TEXT`, `LONG_TEXT`, `MCQ`, `CHECKBOX`, `DROPDOWN`, `RATING_1_TO_5`, `EMAIL`).
- **Auto-Suggest Follow-Up Questions (`POST /api/ai/suggest-questions`)**: Inspects your existing form title and questions and appends 3–5 non-duplicate follow-up questions directly into the editor.
- **Canva-Style Live Visual Customizer**: Split-screen editor with live interactive canvas supporting:
  - 5 preset themes (**Ocean Gradient**, **Minimal Dark**, **Pastel Academic**, **Vibrant Creator**, **Classic White**)
  - Background customization (solid color picker, gradient presets, image URL or file upload via `POST /api/media/upload`)
  - Header banner presets/upload with live adjustable overlay opacity
  - Typography selector (`Inter`, `Poppins`, `Playfair Display`, `Roboto Mono`) and card style toggles
- **Shareable Public Forms (`/forms/:slug`)**: Unique slugs, mandatory respondent email collection (toggleable), and server-side + client-side typed field validation.
- **Results Dashboard (`/builder/:id/results`)**:
  - **Summary View**: Total responses, completion rate KPIs, submission timeline chart, and per-question **Chart.js** visualizations + text answer cards.
  - **Email Breakdown View**: Searchable, filterable table of all respondent email addresses with an interactive slide-over drawer showing each person's complete submission.
  - **Export**: RFC-4180 CSV download (`GET /api/forms/{id}/responses/export`) and a Google Forms API v1 stub (`POST /api/forms/{id}/export/google-forms`).
- **Pre-Seeded Demo Form**: Automatically seeds *"Global Campus Hackathon 2026 — Registration & Tracks"* (`/forms/campus-hackathon-2026`) with 7 diverse questions and 5 sample responses on first startup when the database is empty.

---

## Project Structure

```text
├── backend/                  # Spring Boot 3.4 (Java 17+) REST API + JPA + Gemini service
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/formcraft/
│       │   ├── config/       # CORS & RestClient configuration
│       │   ├── controller/   # FormController, AiController, SubmissionController, MediaController
│       │   ├── dto/          # Request/Response records
│       │   ├── entity/       # Form, Question, Submission, Answer, QuestionType
│       │   ├── exception/    # GlobalExceptionHandler & custom exceptions
│       │   ├── repository/   # Spring Data JPA repositories
│       │   ├── seed/         # DataSeeder (1 styled form + 5 email responses)
│       │   └── service/      # FormService, GeminiAiService, SubmissionService, AnalyticsService, CsvExportService, GoogleFormsExportService, MediaStorageService
│       └── resources/application.properties
├── frontend/                 # Angular 19 standalone app + Tailwind CSS + Chart.js
│   ├── proxy.conf.json       # Proxies /api -> http://localhost:8080 during ng serve
│   └── src/app/
│       ├── components/       # AnalyticsChartComponent (Chart.js)
│       ├── models/           # Theme presets, fonts, card styles, TypeScript DTOs
│       ├── pages/            # HomeFormsComponent, FormBuilderComponent, PublicFormComponent, ResultsDashboardComponent
│       └── services/         # FormApiService
└── README.md
```

---

## Prerequisites

- **Java 17+** (tested with JDK 21) & **Apache Maven 3.9+**
- **Node.js 20+** & **npm**
- **MySQL 8.0+**
- **Google Gemini API Key** (`GEMINI_API_KEY` environment variable)

---

## Setup & Run Instructions

### 1. Configure MySQL & Environment Variables

Update [`backend/src/main/resources/application.properties`](backend/src/main/resources/application.properties) or set environment variables before starting the backend:

```powershell
# PowerShell example
$env:DB_URL = "jdbc:mysql://localhost:3306/formcraft_ai?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your_mysql_password"
$env:GEMINI_API_KEY = "your_gemini_api_key_here"
```

*(Note: `application.properties` uses `createDatabaseIfNotExist=true` so MySQL creates `formcraft_ai` automatically if your user has `CREATE` privileges, or you can run `CREATE DATABASE formcraft_ai;` manually.)*

### 2. Start the Spring Boot Backend

```bash
cd backend
mvn spring-boot:run
```

The API starts on **`http://localhost:8080`** and seeds the sample hackathon form (`slug: campus-hackathon-2026`) with 5 email responses on first boot.

To run backend tests (uses an isolated H2 MySQL-mode test profile):

```bash
cd backend
mvn test
```

### 3. Start the Angular Frontend

```bash
cd frontend
npm install
npm start
```

Open **`http://localhost:4200`** in your browser. (`npm start` runs `ng serve --proxy-config proxy.conf.json`, forwarding `/api/**` calls cleanly to `http://localhost:8080`.)

---

## REST API Reference

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/api/forms` | List all saved forms with question & response counts |
| `POST` | `/api/forms` | Create a new form + questions + Canva theme JSON |
| `GET` | `/api/forms/{id}` | Get full form details by ID |
| `GET` | `/api/forms/slug/{slug}` | Fetch public form by shareable slug |
| `PUT` | `/api/forms/{id}` | Update title, description, email setting, theme, and questions |
| `DELETE` | `/api/forms/{id}` | Delete form (cascades questions, submissions, and answers) |
| `POST` | `/api/ai/generate-form` | Generate `title`, `description`, and typed `questions` via Gemini |
| `POST` | `/api/ai/suggest-questions` | Suggest 3–5 complementary follow-up questions via Gemini |
| `POST` | `/api/forms/{id}/responses` | Validate required fields & submit a response tied to email |
| `GET` | `/api/forms/{id}/responses?search=` | List submissions filtered by email or answer text |
| `GET` | `/api/forms/{id}/analytics` | Aggregated totals, timeline, per-question breakdowns & email summaries |
| `GET` | `/api/forms/{id}/responses/export` | Download all responses as UTF-8 CSV |
| `POST` | `/api/forms/{id}/export/google-forms` | Preview mapped Google Forms API v1 stub payload |
| `POST` | `/api/media/upload` | Upload banner/background image (`multipart/form-data`) |
| `GET` | `/api/media/{filename}` | Serve uploaded image media |
