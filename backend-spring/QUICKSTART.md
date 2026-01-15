# Spring Boot Attendance System - Quick Start Guide

## ⚡ 60 Second Quick Start

### Using Docker (Easiest)
```bash
cd /Users/rohith2801/code/Manish/APP/backend-spring
docker-compose up -d
# Wait 30 seconds for MySQL to start
# API: http://localhost:8000
```

### Manual Start
```bash
cd /Users/rohith2801/code/Manish/APP/backend-spring
mvn clean install
mvn spring-boot:run
```

## 📝 Default Login

```
Email: superadmin@test.com
Password: password123
```

## 🔍 Test the API

### Get Login Token
```bash
curl -X POST http://localhost:8000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "superadmin@test.com",
    "password": "password123"
  }'
```

Response:
```json
{
  "accessToken": "eyJhbGc...",
  "tokenType": "bearer",
  "user": { ... }
}
```

### Use Token in Requests
```bash
TOKEN="your_token_here"
curl -X GET http://localhost:8000/api/users \
  -H "Authorization: Bearer $TOKEN"
```

## 📂 Project Structure

```
src/main/java/com/attendance/
├── controller/   → REST APIs
├── service/      → Business logic
├── repository/   → Database queries
├── entity/       → Database tables
├── dto/          → Request/Response models
└── security/     → JWT & authentication
```

## 🗄️ Database

**Auto-created tables**:
- `users` - User accounts
- `projects` - Project management
- `employees` - Employee records
- `attendance` - Attendance tracking

**Connection**:
```
Host: localhost
Port: 3306
Database: attendance_db
User: root
Password: (empty in .env)
```

## 🔐 Authentication

**Header Format**:
```
Authorization: Bearer <jwt_token>
```

**Token Lifespan**: 24 hours

## 🛠️ Configuration

Edit `src/main/resources/application.properties`:

```properties
# Port
server.port=8000

# Database
spring.datasource.url=jdbc:mysql://localhost:3306/attendance_db
spring.datasource.username=root
spring.datasource.password=

# JWT Secret (change in production!)
app.jwt.secret=your-secret-key-here
```

## 📊 Key Endpoints

| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/api/auth/login` | Get token |
| GET | `/api/users` | List users |
| POST | `/api/projects` | Create project |
| GET | `/api/employees` | List employees |
| POST | `/api/attendance` | Log attendance |
| GET | `/api/dashboard/stats` | Dashboard stats |
| GET | `/api/reports/export` | Export PDF/Excel |

## 🐛 Troubleshooting

### Port 8000 in use
```bash
# Change port in application.properties
server.port=8001
```

### MySQL not running
```bash
# macOS
brew services start mysql

# Docker
docker run -d --name mysql -e MYSQL_ROOT_PASSWORD=root -p 3306:3306 mysql:8.0
```

### Maven build fails
```bash
# Clean cache
mvn clean

# Update Maven
mvn -v  # should be 3.8+

# Verify Java version
java -version  # should be 17+
```

### JWT validation fails
- Ensure `app.jwt.secret` is set
- Ensure token in Authorization header: `Bearer <token>`
- Check token hasn't expired (24 hours default)

## 📚 Documentation Files

- **README.md** - Full API documentation
- **MIGRATION_GUIDE.md** - Detailed migration info
- **COMPARISON.md** - FastAPI vs Spring Boot comparison
- **pom.xml** - Dependencies & build config

## 🚀 Development Tips

### IDE Setup
1. Open project in IntelliJ IDEA or VS Code
2. Install Java Extension Pack (VS Code)
3. Run: `mvn clean install` to download dependencies

### Enable Debug Logging
```properties
logging.level.com.attendance=DEBUG
logging.level.org.springframework.security=DEBUG
```

### Database Seeding
Automatic on first startup. Database must be empty.

### API Testing Tools
- **Postman** - GUI API client
- **cURL** - Command line
- **Insomnia** - REST client
- **REST Client** - VS Code extension

## 🔄 Spring Boot Features

- ✅ **Automatic database creation** (DDL)
- ✅ **Connection pooling** (HikariCP)
- ✅ **Dependency injection** (IoC container)
- ✅ **Transaction management** (@Transactional)
- ✅ **Method-level security** (@PreAuthorize)
- ✅ **Health checks** (/actuator/health)
- ✅ **Request validation** (Bean Validation)

## 📦 Maven Commands

```bash
# Build
mvn clean install

# Run
mvn spring-boot:run

# Test
mvn test

# Package JAR
mvn clean package

# Skip tests
mvn clean install -DskipTests
```

## 🐳 Docker Commands

```bash
# Start with Docker Compose
docker-compose up -d

# View logs
docker-compose logs -f app

# Stop
docker-compose down

# Clean
docker-compose down -v  # removes volumes too
```

## 📞 File Structure Reference

| File | Purpose |
|------|---------|
| `pom.xml` | Maven dependencies |
| `application.properties` | App configuration |
| `docker-compose.yml` | Docker services |
| `README.md` | Full documentation |
| `MIGRATION_GUIDE.md` | Migration details |

## ✅ Verification Checklist

After starting the application:

- [ ] Server runs on http://localhost:8000
- [ ] MySQL database exists: `attendance_db`
- [ ] Tables created automatically
- [ ] Can login with superadmin@test.com
- [ ] Token received and valid
- [ ] Can access `/api/users` with token
- [ ] Dashboard loads at `/api/dashboard/stats`

## 🎯 Next Steps

1. **Test the API** with provided credentials
2. **Create new users** through API
3. **Add projects** and employees
4. **Log attendance** records
5. **Export reports** in PDF/Excel
6. **Deploy** to production

## 💡 Pro Tips

1. Save JWT token to environment variable:
   ```bash
   TOKEN=$(curl -s -X POST http://localhost:8000/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"superadmin@test.com","password":"password123"}' \
     | jq -r '.accessToken')
   ```

2. Use with cURL:
   ```bash
   curl -H "Authorization: Bearer $TOKEN" http://localhost:8000/api/users
   ```

3. Disable auto-seeding (edit DataSeeder.java):
   ```java
   // Comment out the @Bean method
   ```

---

For complete details, see README.md
Questions? Check MIGRATION_GUIDE.md for architecture details

