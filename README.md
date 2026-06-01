# Jamaat Relay App

A web-based live streaming platform for Jamaat communities to broadcast events (Waaz, Majlis, etc.) to authenticated users.

## 🎯 Features

- **User Portal**: Secure login and live YouTube stream viewing
- **Admin Portal**: Complete management dashboard
  - User Management (CRUD, bulk import, enable/disable)
  - Group Management (create groups, manage memberships)
  - Event Management (create events, group-based access control)
  - Settings (Jamaat branding, logo upload)
- **Group-based Access Control**: Restrict events to specific user groups
- **JWT Authentication**: Secure token-based auth with BCrypt hashing
- **Responsive Design**: Works on desktop, tablet, and mobile

## 🏗️ Architecture

- **Frontend**: React 19 + Firebase Hosting
- **Backend**: Spring Boot 3 (Java 17) + Azure Web App
- **Database**: Google Firestore
- **Streaming**: YouTube Live integration

## 🚀 Quick Start

### Prerequisites

- Node.js 16+
- Java 17+
- Maven 3.8+
- Firebase account
- Azure account

### Backend Setup

```bash
cd backend

# Configure application.properties
# Set: firebase.config.path, jwt.secret, cors.allowed.origins

# Build
mvn clean package -DskipTests

# Run locally
mvn spring-boot:run
```

### Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Configure .env
# Set: REACT_APP_API_BASE_URL, REACT_APP_FOOTER_TEXT

# Run locally
npm start

# Build for production
npm run build
```

## 📁 Project Structure

```
jamaat-relay-app/
├── backend/                    # Spring Boot backend
│   ├── src/main/java/its/relay/portal/
│   │   ├── config/            # Firebase, Security config
│   │   ├── constants/         # App constants
│   │   ├── controller/        # REST controllers
│   │   ├── model/             # Data models
│   │   ├── service/           # Business logic
│   │   └── util/              # Utility classes
│   └── pom.xml
├── frontend/                   # React frontend
│   ├── src/
│   │   ├── components/admin/  # Admin components
│   │   ├── hooks/             # Custom React hooks
│   │   └── *.js               # Main components
│   └── package.json
└── docs/                       # Documentation
```

## 🔑 Environment Variables

### Backend (`application.properties`)

```properties
firebase.config.path=/path/to/firebase-credentials.json
jwt.secret=YOUR_SECURE_SECRET_KEY_256_BITS
jwt.expiration.ms=10800000
cors.allowed.origins=https://your-domain.web.app
```

### Frontend (`.env.production`)

```env
REACT_APP_API_BASE_URL=https://your-backend.azurewebsites.net/api/v1
REACT_APP_FOOTER_TEXT=© 2026 Your Jamaat. All rights reserved.
```

## 📚 Key API Endpoints

### User APIs
- `POST /api/v1/login` - User login
- `GET /api/v1/active-event` - Get active event

### Admin APIs
- `POST /api/v1/admin/login` - Admin login
- `GET /api/v1/admin/users` - List users
- `POST /api/v1/admin/users` - Create user
- `POST /api/v1/admin/users/bulk-create` - Bulk create
- `GET /api/v1/admin/events` - List events
- `POST /api/v1/admin/events` - Create event
- `GET /api/v1/admin/groups` - List groups
- `POST /api/v1/admin/groups` - Create group

*Full API documentation in [CUSTOMER_ONBOARDING_GUIDE.md](CUSTOMER_ONBOARDING_GUIDE.md)*

## 🎨 Design

- **Theme**: Golden/Brown (#b28545, #8b6f47)
- **Responsive**: Mobile-first design
- **Accessibility**: Keyboard navigation, ARIA labels

## 🔒 Security

- JWT token authentication
- Rate limiting (5 requests/min for login)
- CORS configuration
- Input validation
- BCrypt password hashing
- XSS protection
- DevTools disabled in production

## 📦 Deployment

### Backend (Azure)

```bash
mvn clean package -DskipTests
az webapp deploy --resource-group rg-jamaat --name jamaat-backend --src-path target/*.jar --type jar
```

### Frontend (Firebase)

```bash
npm run build
firebase deploy --only hosting
```

## 📖 Documentation

- [CUSTOMER_ONBOARDING_GUIDE.md](CUSTOMER_ONBOARDING_GUIDE.md) - Complete customer deployment guide
- [DEPLOYMENT_GUIDE.md](DEPLOYMENT_GUIDE.md) - Production deployment checklist
- [FINAL_CLEANUP_REPORT.md](FINAL_CLEANUP_REPORT.md) - Code optimization details

## 🛠️ Utilities

### Cleanup Script
```bash
./cleanup.sh  # Remove temp files, caches, build artifacts
```

### Password Hash Generator
```bash
cd backend
mvn exec:java -Dexec.mainClass="its.relay.portal.util.PasswordHashGenerator" -Dexec.args="YourPassword"
```

## 📊 Tech Stack

**Backend:**
- Spring Boot 3.x
- Java 17
- Firebase Admin SDK
- JWT (jjwt)
- Resilience4j (rate limiting)

**Frontend:**
- React 19
- React Router 7
- Axios
- Plyr (video player)
- Firebase SDK

## 🎯 Git Workflow

```bash
# Initial commit
git add .
git commit -m "Initial commit - Jamaat Relay App v1.0"
git push origin main

# Feature branch workflow
git checkout -b feature/your-feature
git commit -m "Add: your feature description"
git push origin feature/your-feature
```

## 📝 License

Proprietary and confidential.

## 📞 Support

- Create an issue in the repository
- Email: support@yourcompany.com

---

**Version:** 1.0.0  
**Last Updated:** June 2026  
**Status:** Production Ready ✅
