# Hostel Management System

A learning-oriented hostel operations application built with Java 17, Spring Boot 3.4.12, Spring Data JPA, MySQL, Spring Security, JWT, validation, Swagger/OpenAPI, and a vanilla HTML/CSS/JavaScript frontend.

## Included modules
- JWT login and roles (ADMIN, WARDEN, STUDENT)
- Student records: create, search, pagination, update, deactivate
- Rooms: create, allocate and vacate beds
- Complaints: submit and update status
- Payments: create and mark paid
- Notices: publish and view
- Attendance: mark and view
- Dashboard summary
- Global exception handling, DTOs, validation, and layered services

## Requirements
- JDK 17+
- Maven 3.8+
- MySQL 8+

## Local setup
1. Create a MySQL database, or allow the JDBC URL to create it:
   `CREATE DATABASE hostel_db;`
2. Set `DB_USERNAME` and `DB_PASSWORD` environment variables, or edit `backend/src/main/resources/application.properties`.
3. Set a private Base64-encoded JWT secret using `JWT_SECRET` (at least 32 decoded bytes).
4. Run the backend:
   ```bash
   cd backend
   mvn clean test
   mvn spring-boot:run
   ```
5. Open Swagger at `http://localhost:8080/swagger-ui/index.html`.
6. Serve the frontend:
   ```bash
   cd frontend
   python -m http.server 5500
   ```
   Then open `http://localhost:5500`.

## Development administrator
Default local-only credentials:
- Email: `admin@hostel.local`
- Password: `ChangeMe123!`

Override with `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD`. Change these before sharing or deploying. Never commit real secrets.

## Important implementation notes
- Java packages use `com.hostel.model` for JPA entities.
- Frontend stores the JWT in `sessionStorage` for this local demo.
- The current frontend uses a simple modal form workflow and is intended as a portfolio/demo UI.
- The student and room APIs use DTO responses; the operations APIs currently return entity objects. Review lazy-loading/serialization behavior and consider introducing response DTOs before production.
- Student self-service access is limited and requires account-to-student linking and ownership checks before real student use.
- `ddl-auto=update` is convenient for local development. Use schema migrations such as Flyway for controlled deployments.
- This is not production-certified. Add HTTPS, secrets management, audit logging, rate limiting, backups, monitoring, comprehensive tests, and a security review before deployment.

## API overview
- `POST /api/auth/login`
- `GET /api/dashboard`
- `/api/students`
- `/api/rooms`
- `POST /api/rooms/{roomId}/allocate/{studentId}`
- `POST /api/rooms/vacate/{studentId}`
- `/api/complaints`
- `/api/payments`
- `/api/notices`
- `/api/attendance`

Protected APIs require `Authorization: Bearer <token>`.
