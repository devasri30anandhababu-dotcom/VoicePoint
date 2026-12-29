# VoicePoint – Smart Feedback & Management Portal

> **Your Voice. Your Feedback. Better Management.**

VoicePoint is an organization-wide feedback management platform built with **HTML5 / CSS3 / Vanilla JavaScript**, **Java 17 + Spring Boot 3.2**, **Spring Security**, **Spring Data JPA / Hibernate**, and **MySQL 8**.

---

## Project Structure

```text
VoicePoint/
├── frontend/                  # HTML5, CSS3, Vanilla JS (18 pages, Light Sky Blue & Black theme)
│   ├── index.html
│   ├── login.html
│   ├── register.html
│   ├── user-dashboard.html
│   ├── submit-feedback.html
│   ├── my-feedback.html
│   ├── feedback-details.html
│   ├── notifications.html
│   ├── profile.html
│   ├── admin-dashboard.html
│   ├── manage-campaigns.html
│   ├── manage-students.html
│   ├── manage-feedback.html
│   ├── manage-staff.html
│   ├── manage-departments.html
│   ├── manage-categories.html
│   ├── manage-feedback-types.html
│   ├── manage-users.html
│   ├── css/style.css
│   └── js/
│       ├── api.js
│       ├── auth.js
│       ├── charts.js
│       └── pages/
├── backend/                   # Java 17 + Spring Boot 3.2 + Maven
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/voicepoint/
│       │   ├── config/
│       │   ├── controller/
│       │   ├── dto/
│       │   ├── entity/
│       │   ├── exception/
│       │   ├── repository/
│       │   ├── security/
│       │   ├── service/
│       │   └── util/
│       ├── main/resources/application.properties
│       └── test/java/com/voicepoint/
├── database/
│   └── schema.sql             # MySQL 8 normalized schema (10 tables + catalog seeds)
├── .env.example
├── .gitignore
└── README.md
```

---

## Prerequisites (Windows)

- **Java 17+** (`java -version`)
- **Maven 3.9+** (`mvn -version`)
- **MySQL 8.0+** (`mysql --version`)
- **Python 3** (optional, to serve the Vanilla JS frontend locally) or VS Code Live Server

---

## 1. MySQL Database Setup (Windows PowerShell)

```powershell
# Login to MySQL and execute schema.sql
mysql -u root -p -e "source C:/path/to/VoicePoint/database/schema.sql"
```

Verify tables:
```powershell
mysql -u root -p -D voicepoint_db -e "SHOW TABLES;"
```

---

## 2. Configure Environment & Start Combined App (Windows PowerShell)

Frontend files are bundled directly inside `backend/src/main/resources/static/`, so **one command** starts both the frontend and backend together on a single link:

```powershell
cd VoicePoint\backend

$env:DB_URL="jdbc:mysql://localhost:3306/voicepoint_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your-mysql-password"
$env:CORS_ALLOWED_ORIGINS="http://localhost:8080,http://127.0.0.1:8080"

# First-run Admin bootstrap (never hardcoded in source)
$env:VOICEPOINT_ADMIN_NAME="System Administrator"
$env:VOICEPOINT_ADMIN_EMAIL="admin@voicepoint.local"
$env:VOICEPOINT_ADMIN_PASSWORD="ReplaceWithStrongPassword!123"

# Optional demo staff seeding (set true only for local workshops)
$env:VOICEPOINT_SEED_DEMO_STAFF="false"

mvn spring-boot:run
```

Open your browser at **ONE combined link**: **`http://localhost:8080`**

*(The separate `VoicePoint/frontend/` folder is also kept for easy editing; after editing files there, copy them into `VoicePoint/backend/src/main/resources/static/` or serve separately on port 5500.)*

---

## 4. Privacy & Anonymity Model

VoicePoint supports three submission modes:

1. **Anonymous Feedback**: No user account reference, name, email, or IP address is attached to the feedback row. A random `trackingCode` (e.g. `VP-7K9M-2Q4P`) and one-time `trackingSecret` are returned once. Only the **BCrypt hash** of the secret is stored in MySQL. *Note: Anonymous means identity is not collected or linked in the application database; external web servers, reverse proxies, or network infrastructure may still retain standard transport logs.*
2. **Identified Feedback**: Linked to the signed-in user account so authorized recipients can respond and the user can track updates.
3. **Confidential Feedback**: Forced to `ADMIN_ONLY` visibility. Strictly excluded from all Staff queries and endpoints — even when a Staff member is the subject of the report.

---

## 5. REST API Reference

### Authentication
- `POST /api/auth/register` — Register a `USER` account
- `POST /api/auth/login` — Establish secure session cookie
- `POST /api/auth/logout` — Invalidate session cookie
- `GET /api/auth/me` — Current authenticated user profile
- `GET /api/auth/csrf` — Retrieve CSRF token cookie (`XSRF-TOKEN`)

### Public Catalogs & Anonymous Tracking
- `GET /api/catalog/departments`
- `GET /api/catalog/categories`
- `GET /api/catalog/feedback-types`
- `GET /api/catalog/staff` (non-sensitive display list: id, name, department)
- `POST /api/feedback/anonymous`
- `POST /api/feedback/anonymous/track`

### User Feedback (`ROLE_USER`, `ROLE_STAFF`, `ROLE_ADMIN`)
- `POST /api/feedback`
- `GET /api/feedback/my`
- `GET /api/feedback/{id}`
- `PUT /api/feedback/{id}` (edit own open feedback or reopen resolved feedback)
- `DELETE /api/feedback/{id}` (only own `SUBMITTED` feedback)

### Staff Workspace (`ROLE_STAFF`, `ROLE_ADMIN`)
- `GET /api/staff/feedback` (strictly excludes `CONFIDENTIAL` / `ADMIN_ONLY`)
- `GET /api/staff/feedback/{id}`
- `PUT /api/staff/feedback/{id}/status`
- `POST /api/staff/feedback/{id}/responses`

### Admin Workspace (`ROLE_ADMIN`)
- `GET /api/admin/feedback`
- `GET /api/admin/dashboard/stats`
- `POST /api/admin/feedback/{id}/assign`
- `PUT /api/admin/feedback/{id}/priority`
- `PUT /api/admin/feedback/{id}/visibility`
- `GET/POST/PUT/DELETE /api/admin/staff`
- `GET/POST/PUT/DELETE /api/admin/departments`
- `GET/POST/PUT/DELETE /api/admin/categories`
- `GET/POST/PUT/DELETE /api/admin/feedback-types`
- `GET/PUT /api/admin/users`

### Scheduled Feedback Campaigns & Class Reports
- `GET /api/campaigns/my` — Student view of Pending (Open), Submitted, and Closed (Expired) forms
- `POST /api/campaigns/{id}/submit` — Submit feedback before the form's `dueAt` deadline (locked after expiry)
- `GET /api/staff/students` / `POST /api/staff/students` — Staff/Admin student management
- `GET /api/staff/campaigns` / `POST /api/staff/campaigns` — Create scheduled feedback forms with due date & time
- `PUT /api/staff/campaigns/{id}/due-date` — Update a feedback form's due date & time
- `GET /api/staff/campaigns/{id}/report` — Class-wise Total, Submitted, and Pending student report
- `POST /api/staff/campaigns/{id}/notify-pending` — Send reminder notifications to pending students (all or single `?studentId=`)

### Notifications
- `GET /api/notifications`
- `PUT /api/notifications/{id}/read`
- `PUT /api/notifications/read-all`

---

## 6. Running Backend Tests

```powershell
cd VoicePoint\backend
mvn test
```

> **Environment note:** The generated Spring Boot test suite uses JUnit 5, Spring Boot Test, Spring Security Test, and H2 (test scope) so tests run cleanly without needing a separate live MySQL instance during `mvn test`. Always execute `mvn test` locally on a machine with Java 17+ and Maven installed to verify results before deployment.
