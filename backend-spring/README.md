# Attendance System API - Spring Boot

This is a Java Spring Boot version of the Attendance System API, converted from the original FastAPI Python backend. It uses MySQL as the database and includes support for user authentication, project management, employee tracking, and attendance records with PDF/Excel export functionality.

## Prerequisites

- Java 17 or higher
- Maven 3.8.1 or higher
- MySQL 8.0 or higher
- Git

## Quick Start

### Option 1: Using Docker Compose (Recommended)

```bash
# Navigate to the project root
cd /path/to/backend-spring

# Start MySQL and the Spring Boot app
docker-compose up -d

# The API will be available at http://localhost:8000
```

### Option 2: Manual Setup

1. **Install MySQL** (if not already installed):
   - macOS: `brew install mysql` and `brew services start mysql`
   - Or use Docker: `docker run -d --name attendance-mysql -e MYSQL_ROOT_PASSWORD=rootpassword -e MYSQL_DATABASE=attendance_db -p 3306:3306 mysql:8.0`

2. **Create the database**:
   ```bash
   mysql -u root -p
   CREATE DATABASE attendance_db;
   EXIT;
   ```

3. **Build the project**:
   ```bash
   mvn clean install
   ```

4. **Run the application**:
   ```bash
   mvn spring-boot:run
   ```

   Or run the JAR directly:
   ```bash
   java -jar target/attendance-system-1.0.0.jar
   ```

The API will be available at `http://localhost:8000`

## Configuration

Edit `src/main/resources/application.properties` to customize:

```properties
# Server
server.port=8000

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/attendance_db
spring.datasource.username=root
spring.datasource.password=your_password

# JWT
app.jwt.secret=your-secret-key-change-in-production-min-32-chars-long
app.jwt.expiration.ms=86400000

# CORS
app.cors.allowed-origins=*
```

## API Endpoints

### Authentication
- `POST /api/auth/register` - Register a new user
- `POST /api/auth/login` - Login and get JWT token
- `GET /api/auth/me` - Get current user info

### Users (Super Admin only)
- `GET /api/users` - Get all users
- `POST /api/users` - Create a new user
- `PUT /api/users/{userId}` - Update a user
- `DELETE /api/users/{userId}` - Delete a user

### Projects
- `GET /api/projects` - Get projects (filtered for admins)
- `POST /api/projects` - Create a new project (super admin only)
- `PUT /api/projects/{projectId}` - Update a project (super admin only)
- `DELETE /api/projects/{projectId}` - Delete a project (super admin only)

### Employees
- `GET /api/employees` - Get employees
- `POST /api/employees` - Create a new employee
- `PUT /api/employees/{employeeId}` - Update an employee
- `DELETE /api/employees/{employeeId}` - Delete an employee

### Attendance
- `GET /api/attendance` - Get attendance records
- `POST /api/attendance` - Create/update attendance records

### Dashboard
- `GET /api/dashboard/stats` - Get dashboard statistics

### Reports
- `GET /api/reports/export` - Export attendance reports (PDF or Excel)
  - Query params: `format` (pdf/excel), `projectId`, `month`, `year`

## Example API Calls

### Login
```bash
curl -X POST http://localhost:8000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "superadmin@test.com",
    "password": "password123"
  }'
```

### Get All Users
```bash
curl -X GET http://localhost:8000/api/users \
  -H "Authorization: Bearer YOUR_TOKEN"
```

### Create Project
```bash
curl -X POST http://localhost:8000/api/projects \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "New Project",
    "description": "Project description"
  }'
```

### Update Attendance
```bash
curl -X POST http://localhost:8000/api/attendance \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "records": {
      "01": {"status": "present", "notes": ""},
      "02": {"status": "absent", "notes": "Sick leave"}
    }
  }' \
  -G \
  -d "employeeId=EMPLOYEE_ID" \
  -d "projectId=PROJECT_ID" \
  -d "month=1" \
  -d "year=2024"
```

### Export Report
```bash
curl -X GET "http://localhost:8000/api/reports/export?format=pdf" \
  -H "Authorization: Bearer YOUR_TOKEN" \
  -o attendance_report.pdf
```

## Database Seeding

The database will be automatically seeded on first application startup with:
- 2 users (super_admin and admin)
- 3 projects
- 7 employees
- 5 attendance records

**Default credentials**:
- Super Admin: `superadmin@test.com` / `password123`
- Admin: `admin@test.com` / `password123`

To disable auto-seeding, comment out the `DataSeeder` bean or set a skip flag in properties.

## Project Structure

```
src/main/java/com/attendance/
├── AttendanceSystemApplication.java    # Main Spring Boot application
├── controller/                         # REST API Controllers
│   ├── AuthController.java
│   ├── UserController.java
│   ├── ProjectController.java
│   ├── EmployeeController.java
│   ├── AttendanceController.java
│   ├── DashboardController.java
│   └── ReportController.java
├── service/                            # Business Logic Services
│   ├── UserService.java
│   ├── ProjectService.java
│   ├── EmployeeService.java
│   ├── AttendanceService.java
├── repository/                         # JPA Repositories
│   ├── UserRepository.java
│   ├── ProjectRepository.java
│   ├── EmployeeRepository.java
│   └── AttendanceRepository.java
├── entity/                             # JPA Entities
│   ├── User.java
│   ├── Project.java
│   ├── Employee.java
│   └── Attendance.java
├── dto/                                # Data Transfer Objects
│   ├── UserDto.java
│   ├── ProjectDto.java
│   ├── EmployeeDto.java
│   ├── AttendanceDto.java
│   └── TokenDto.java
├── security/                           # Security Configuration & JWT
│   ├── SecurityConfig.java
│   ├── JwtTokenProvider.java
│   ├── JwtAuthenticationFilter.java
│   └── CustomUserDetailsService.java
└── util/                               # Utilities
    └── DataSeeder.java                 # Database Seeding
```

## Dependencies

Key dependencies include:
- Spring Boot 3.2.1
- Spring Data JPA
- Spring Security
- MySQL Connector/J 8.2.0
- JJWT 0.12.3 (JWT)
- iText 7.2.5 (PDF generation)
- Apache POI 5.0.0 (Excel generation)
- Lombok

## Security Features

- JWT-based authentication
- Role-based access control (super_admin, admin)
- Password hashing with BCrypt
- CORS support
- Method-level security with @PreAuthorize

## Troubleshooting

### MySQL Connection Issues
- Ensure MySQL is running: `brew services start mysql` or Docker container is running
- Check connection string in `application.properties`
- Verify database exists: `mysql -u root -p -e "SHOW DATABASES;"`

### Build Issues
- Clear Maven cache: `mvn clean`
- Ensure Java 17+: `java -version`
- Update Maven: `mvn -v`

### Port Already in Use
- Change port in `application.properties`: `server.port=8001`

## API Documentation

Interactive API docs are available at: `http://localhost:8000/swagger-ui.html` (if Springdoc OpenAPI is added)

## Development

### Running Tests
```bash
mvn test
```

### Code Formatting
```bash
mvn spotless:apply
```

## Deployment

### JAR Build
```bash
mvn clean package
java -jar target/attendance-system-1.0.0.jar
```

### Docker Build
```bash
docker build -t attendance-system .
docker run -p 8000:8000 --name attendance-app attendance-system
```

## License

This project is provided as-is for educational and development purposes.

## Support

For issues or questions, please refer to the original FastAPI version in the `backend/` directory.

