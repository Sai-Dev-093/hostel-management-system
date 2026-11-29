# Hostel Management System

A full-stack hostel operations application built with **Java 17, Spring Boot, Spring Data JPA, MySQL, Spring Security, JWT, HTML, CSS, and vanilla JavaScript**. It supports hostel administrators, wardens, and students through role-based access.

## Live Application

| Component | Link |
|---|---|
| **Live frontend** | [Hostel Management System](https://hostel-management-system-rnv3.netlify.app/) |
| **Backend API base URL** | [Railway backend](https://hostel-management-system-production-a63c9ecd.up.railway.app) |
| **Source code** | [GitHub repository](https://github.com/Sai-Dev-093/hostel-management-system) |

> **Deployment availability notice**  
> This demonstration is hosted using free-tier or trial-based services. The live frontend, backend, or database may become temporarily unavailable if provider trial credits expire, free usage limits are reached, or hosting policies change. The source code remains available in the GitHub repository.

The backend URL is an API host, not a standalone website homepage. Application endpoints are under `/api` and protected endpoints require a valid JWT. Swagger/OpenAPI is disabled in the production profile; local API documentation is available while running the backend locally.

## Features

### Authentication and access control
- Login and student registration
- JWT-based authentication
- Role-based access for `ADMIN`, `WARDEN`, and `STUDENT`
- Password hashing and password-policy validation

### Student management
- Create and view student records
- Search and paginate student records
- Update and deactivate student accounts
- Link student profiles with user accounts

### Room management
- Create and list rooms
- Allocate rooms to students
- Vacate rooms
- Track room capacity, occupancy, and available beds
- Transactional allocation/vacating with pessimistic repository locking

### Hostel operations
- Submit and manage complaints
- Create payments and mark payments as paid
- Mark and view attendance
- Publish and view notices
- View dashboard statistics

### Backend capabilities
- Layered Controller–Service–Repository structure
- Spring Data JPA and Hibernate
- DTOs and request validation
- Centralized exception handling
- Transaction management
- Pagination and search
- Swagger/OpenAPI for local development
- JUnit, Mockito, Spring Security tests, and H2-based integration tests

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 17 | Backend programming language |
| Spring Boot 3.2.5 | Backend framework |
| Spring Web | REST APIs |
| Spring Data JPA / Hibernate | ORM and database access |
| Spring Security | Authentication and authorization |
| JWT (JJWT 0.12.5) | Token-based authentication |
| MySQL | Relational database |
| HTML, CSS, JavaScript | Frontend |
| Maven | Build and dependency management |
| JUnit 5 and Mockito | Automated tests |
| H2 | Test database for integration tests |
| Swagger / OpenAPI | Local API documentation |
| Netlify | Frontend hosting |
| Railway | Backend and MySQL hosting for the current demo |

## Project Structure

```text
hostel-management-system/
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/hostel/
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── entity/
│   │   │   │   ├── exception/
│   │   │   │   ├── repository/
│   │   │   │   ├── security/
│   │   │   │   └── service/
│   │   │   └── resources/
│   │   │       ├── application.properties
│   │   │       ├── application-dev.properties
│   │   │       └── application-prod.properties
│   │   └── test/
│   │       ├── java/com/hostel/
│   │       │   ├── controller/
│   │       │   ├── integration/
│   │       │   ├── security/
│   │       │   └── service/
│   │       └── resources/
│   │           └── application-test.properties
│   └── (backend source and test folders are configured in the root Maven POM)
├── frontend/
│   ├── css/
│   │   └── style.css
│   ├── js/
│   │   └── app.js
│   └── index.html
├── pom.xml
├── .gitignore
└── README.md
```

The Maven `pom.xml` is in the repository root and configures the source, test, and resource directories under `backend/`. Run Maven commands from the repository root.

## Requirements

- JDK 17 or later
- Maven 3.8 or later
- MySQL 8 or later
- Python 3 (only if using Python's simple frontend development server)

## Run Locally

### 1. Clone the repository

```bash
git clone https://github.com/Sai-Dev-093/hostel-management-system.git
cd hostel-management-system
```

### 2. Create the database

Start MySQL and run:

```sql
CREATE DATABASE hostel_db;
```

### 3. Configure environment variables

The application reads configuration from environment variables. For Windows PowerShell, set values in the same terminal session used to run the backend:

```powershell
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_URL="jdbc:mysql://localhost:3306/hostel_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
$env:DB_USER="root"
$env:DB_PASS="YOUR_MYSQL_PASSWORD"
$env:JWT_SECRET="YOUR_BASE64_ENCODED_SECRET"
$env:ADMIN_PASSWORD="YOUR_LOCAL_ADMIN_PASSWORD"
```

Use your own local MySQL password and a strong, private JWT secret. Never commit real credentials, JWT secrets, or `.env` files to GitHub. The local development profile is selected by default if `SPRING_PROFILES_ACTIVE` is not set.

### 4. Run backend tests and start Spring Boot

Run these commands from the repository root:

```bash
mvn clean test
mvn spring-boot:run
```

The backend runs locally at `http://localhost:8080`.

The latest full test run recorded for this project completed with **178 tests, 0 failures, 0 errors, and 0 skipped**. Run the test command above to verify the current checkout.

### 5. Run the frontend locally

Open a second terminal:

```powershell
cd frontend
python -m http.server 5500
```

Open `http://localhost:5500` in your browser.

The committed frontend is configured to use the deployed Railway API. To use a locally running backend instead, set `API_BASE_URL` near the top of `frontend/js/app.js` to:

```javascript
const API_BASE_URL = "http://localhost:8080/api";
```

The development CORS configuration allows the local frontend origins `http://localhost:5500` and `http://127.0.0.1:5500`.

## API Overview

The main API groups include:

| API | Purpose |
|---|---|
| `/api/auth/register` | Student registration |
| `/api/auth/login` | Login and JWT issuance |
| `/api/dashboard` | Dashboard statistics |
| `/api/students` | Student management |
| `/api/rooms` | Room management and allocation/vacating |
| `/api/complaints` | Complaint submission and management |
| `/api/payments` | Payment management |
| `/api/attendance` | Attendance management |
| `/api/notices` | Notice publishing and viewing |
| `/api/me` | Student's own profile and related information |

Protected endpoints require an `Authorization: Bearer <token>` header. Access depends on the authenticated user's role and the endpoint's authorization rules.

## API Documentation

When running locally with the development profile:

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Swagger UI and OpenAPI endpoints are disabled by the production configuration.

## Testing

The project includes service-layer unit tests, controller tests, security/JWT tests, and H2-backed integration tests. Run the complete suite from the repository root:

```bash
mvn clean test
```

## Security and Deployment Notes

- Passwords are hashed before storage.
- JWT signing secrets and database credentials are supplied through environment variables.
- Production uses the `prod` Spring profile and Hibernate schema validation (`ddl-auto=validate`).
- Production CORS must contain the deployed frontend origin.
- Do not expose database credentials or JWT secrets in screenshots, source control, or public documentation.
- This is a portfolio demonstration, not a production-certified hostel system. Review security, privacy, operational monitoring, and backup requirements before using it for real resident data.

## Author

**Sai Biswanath Nayak**  
GitHub: [Sai-Dev-093](https://github.com/Sai-Dev-093)
