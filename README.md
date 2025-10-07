# Registration Management System

A comprehensive educational registration platform built with Spring Boot backend and Angular frontend.

## 📦 Repository Structure

This project is split into **two separate repositories**:

### 🔄 Backend Repository (This Repository)
**Contains:** Spring Boot application, database schema, API endpoints, and infrastructure
- `registration-management-backend/` - Spring Boot application
- `infra/` - Docker infrastructure (PostgreSQL, MinIO, RabbitMQ, Redis, OpenSearch)
- Backend documentation and configuration files

### 🎨 Frontend Repository (Separate Repository) 
**Contains:** Angular application with modern UI components
- Complete Angular 17+ standalone components
- Reactive forms and signal-based state management
- Landing page, registration stepper, admin dashboard
- Modern TypeScript with strict typing

## 🚀 Quick Start

### Backend Setup (This Repository)
1. **Start Infrastructure Services:**
   ```bash
   cd infra
   ./scripts/start-local.sh
   ```

2. **Run Backend:**
   ```bash
   cd registration-management-backend/registration-management-backend
   ./mvnw spring-boot:run
   ```

3. **Backend runs on:** http://localhost:8080

### Frontend Setup (Separate Repository)
1. **Clone the frontend repository separately**
2. **Install dependencies:**
   ```bash
   npm install
   ```

3. **Start development server:**
   ```bash
   npm start
   ```

4. **Frontend runs on:** http://localhost:4200

## 🏗️ Architecture Overview

### Backend Features
- **Spring Boot 3.x** with Java 21
- **JWT Authentication** with role-based access control
- **Document Management** with MinIO S3-compatible storage
- **OCR Processing** for document validation
- **Email Notifications** with MJML templates
- **Admin Workflow** with application processing pipeline
- **RESTful APIs** following OpenAPI 3.0 standards

### Frontend Features
- **Angular 17+** with standalone components
- **Signal-based State Management** for reactive UI
- **Modern Control Flow** (@if, @for, @switch)
- **Progressive Registration Stepper** with auto-save
- **Admin Dashboard** with real-time notifications
- **Responsive Design** with modern UX practices

## 📡 API Integration

The frontend connects to the backend via RESTful APIs:
- **Base URL:** http://localhost:8080/api/v1
- **Authentication:** JWT tokens with automatic refresh
- **Document Upload:** Presigned S3 URLs for secure file handling

## 🗄️ Database Schema

Key entities:
- **Users** - Authentication and roles
- **Applications** - Student registration data
- **Documents** - File references and metadata
- **Audit Logs** - Complete action history

## 🔐 Authentication Flow

1. **Public Access** - Landing page accessible to all
2. **Guest Mode** - Registration without account creation
3. **User Login** - Access to registration and profile
4. **Admin Login** - Application review and processing

## 🛠️ Development Notes

### Environment Setup
- Backend uses `infra/.env.local` for configuration
- Frontend uses Angular environment files
- All credentials shown are for development only

### Testing Credentials
- **Admin:** admin@example.com / admin123
- **User:** user@example.com / user123

## 📚 Documentation

- `ADMIN_USAGE.md` - Admin panel usage guide
- `OAUTH2_SETUP_INSTRUCTIONS.md` - OAuth2 configuration
- `backend/README.md` - Detailed backend setup
- Frontend README in separate repository

## 🔧 Troubleshooting

1. **Backend Issues:** Check infrastructure services are running
2. **Frontend Issues:** Verify API connection and CORS configuration
3. **Database:** Use Adminer at http://localhost:8081
4. **Storage:** MinIO console at http://localhost:9001

## 📝 License

This project is for educational purposes.
