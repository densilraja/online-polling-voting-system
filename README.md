# 🗳️ Online Polling and Voting System

A full-stack web application for creating and participating in polls and votes 
with secure authentication and real-time results.

## 🛠️ Tech Stack

| Layer     | Technology              |
|-----------|-------------------------|
| Frontend  | React 19, Vite, Tailwind CSS, Recharts |
| Backend   | Java 21, Spring Boot 3, REST APIs |
| Database  | MySQL                   |
| Auth      | JWT / Spring Security   |
| Tools     | Postman, IntelliJ, VS Code |

## ✨ Features

- 🔐 User registration and login with JWT authentication
- 🗂️ Admin management of positions (elections), candidates and users
- ✅ One vote per user per position, enforced in the database
- ⏱️ Voting closes automatically at a position's end time
- 🚫 Blocked users cannot log in or vote
- 📊 Results, winner and turnout visible to admins
- 🛡️ Input validation and role-based access control

## 📁 Project Structure
```
online-polling-voting-system/
├── Backend/                        # Spring Boot application
│   ├── src/main/java/com/raja/Backend/
│   │   ├── config/                 # Security, CORS, admin bootstrap
│   │   ├── controller/             # REST controllers
│   │   ├── dto/                    # Request/response objects
│   │   ├── entity/                 # JPA entities
│   │   ├── exception/              # Custom exceptions + global handler
│   │   ├── repository/             # Spring Data repositories
│   │   ├── security/               # JWT service and filter
│   │   └── service/                # Business logic
│   ├── .env.example
│   └── pom.xml
├── Frontend/                       # React (Vite) application
│   ├── src/
│   │   ├── components/             # Reusable UI components
│   │   ├── pages/                  # Route-level pages
│   │   └── services/               # API calls
│   ├── .env.example
│   └── package.json
└── README.md
```

## ⚙️ Getting Started

### Prerequisites
- Java 21
- Node.js 20+
- MySQL 8+
- Maven (or use the bundled `./mvnw`)

### Database Setup
```sql
CREATE DATABASE polling_db;
```
Tables are created automatically by Hibernate on first start.

### Backend Setup

All secrets come from environment variables, never from committed files.
Copy the example file and fill in your own values:

```bash
cd Backend
cp .env.example .env
```

| Variable | Required | Description |
|----------|----------|-------------|
| `DB_URL` | yes | JDBC URL, e.g. `jdbc:mysql://localhost:3306/polling_db` |
| `DB_USERNAME` / `DB_PASSWORD` | yes | Database credentials |
| `JWT_SECRET` | yes | Base64 secret of at least 32 bytes (`openssl rand -base64 32`) |
| `ADMIN_EMAIL` | no | Initial admin email (default `admin@votex.com`) |
| `ADMIN_PASSWORD` | first run | Initial admin password; the admin is only created when this is set |
| `CORS_ALLOWED_ORIGINS` | no | Comma-separated frontend URLs (default `http://localhost:5173`) |
| `UPLOAD_DIR` | no | Folder for candidate images (default `~/votex-uploads`) |
| `JWT_EXPIRATION_MS` | no | Token lifetime (default 7 days) |

```bash
./mvnw spring-boot:run
```

Run the tests (uses an in-memory H2 database, no MySQL needed):
```bash
./mvnw test
```

Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

### Frontend Setup
```bash
cd Frontend
cp .env.example .env    # set VITE_API_URL if the backend is not on localhost:8080
npm install
npm run dev
```

## 🔗 API Endpoints

| Method | Endpoint | Access | Description |
|--------|----------|--------|-------------|
| POST | `/auth/register` | public | Register a new user |
| POST | `/auth/login` | public | Login and get a JWT |
| GET | `/user/positions` | user | List positions |
| GET | `/user/candidates` | user | List candidates |
| POST | `/user/votes/{candidateId}` | user | Cast a vote as the logged-in user |
| GET | `/user/votes/my-positions` | user | Position IDs the logged-in user has voted for |
| GET/POST/PUT/DELETE | `/admin/positions` | admin | Manage positions |
| GET/POST/DELETE | `/admin/candidates` | admin | Manage candidates |
| GET/POST/PUT/DELETE | `/admin/users` | admin | Manage users (incl. `/block/{id}`, `/unblock/{id}`) |
| POST | `/admin/upload/image` | admin | Upload a candidate image (JPG/PNG/GIF/WEBP, max 5MB) |
| GET | `/results/position/{id}` | admin | Vote counts per candidate |
| GET | `/results/winner/{id}` | admin | Leading candidate |
| GET | `/results/votes/position/{id}` | admin | Anonymised vote list |
| GET | `/results/total-votes`, `/results/total-voters` | admin | Turnout figures |

## 📸 Screenshots

## Poll Dashboard
<img width="1915" height="967" alt="Screenshot 2026-06-08 152714" src="https://github.com/user-attachments/assets/a1fde008-c558-4225-95d7-5e80ca519ca9" />

## Users
<img width="1918" height="971" alt="Screenshot 2026-06-08 152728" src="https://github.com/user-attachments/assets/d6d3465d-0f6f-4471-a1e3-2c882f0a6834" />

## Candidates
<img width="1918" height="972" alt="Screenshot 2026-06-08 152740" src="https://github.com/user-attachments/assets/b440a67f-44cb-4523-82e9-2e5a4bc45f44" />

## Positions
<img width="1918" height="972" alt="Screenshot 2026-06-08 152749" src="https://github.com/user-attachments/assets/01ea00fd-3b87-427d-ab1f-830b574f2697" />

## Poll Settings
<img width="1918" height="970" alt="Screenshot 2026-06-08 152801" src="https://github.com/user-attachments/assets/7cb5bc2e-158e-4f3c-bcb3-8726f8c6b5a8" />

## Analytics
<img width="1918" height="967" alt="Screenshot 2026-06-08 152812" src="https://github.com/user-attachments/assets/3669a87f-faa0-4f4d-bc04-96cc409b4dd5" />

## User Page
<img width="1918" height="971" alt="Screenshot 2026-06-08 152836" src="https://github.com/user-attachments/assets/c4dc2b5e-7fbc-4b4d-a0fe-284fca0c15b5" />


## 👤 Author
**Irudhaya Densil Raja J**  
[LinkedIn](https://www.linkedin.com/in/densilraja/) | 
[Portfolio](https://densilraja.github.io/portfolio-website/) | 
[GitHub](https://github.com/densilraja)

## 📜 License
This project is open source and available under the [MIT License](LICENSE).
