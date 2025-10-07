# OAuth2 Setup Instructions

## 1. Get Google OAuth2 Credentials

1. Go to [Google Cloud Console](https://console.cloud.google.com/)
2. Create or select a project
3. Enable Google+ API:
   - Go to APIs & Services > Library
   - Search for "Google+ API" and enable it
4. Create OAuth2 Credentials:
   - Go to APIs & Services > Credentials
   - Click "Create Credentials" > "OAuth 2.0 Client IDs"
   - Choose "Web application"
   - Name: "Registration Management App"
   - Authorized JavaScript origins:
     - http://localhost:4200
     - http://localhost:8080
   - Authorized redirect URIs:
     - http://localhost:8080/oauth2/callback/google
     - http://localhost:4200/auth/callback

## 2. Update Your .env.local File

Copy the Client ID and Client Secret from Google Cloud Console and create/update your `infra/.env.local` file:

```env
# Required for email notifications
GMAIL_USERNAME=your-email@gmail.com  
GMAIL_PASSWORD=your-app-specific-password

# Replace these with your actual Google OAuth2 credentials
GOOGLE_CLIENT_ID=123456789-abcdef.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=GOCSPX-your-actual-secret-here
```

**Security Note:** The application.properties no longer contains default credentials. All secrets must be provided via environment variables for security.

## 3. Test OAuth2 Flow

1. Start your backend:
   ```bash
   cd registration-management-backend/registration-management-backend
   mvn spring-boot:run
   ```

2. Start your frontend:
   ```bash
   cd registration-management-frontend
   npm start
   ```

3. Navigate to: http://localhost:4200
4. Click "Continue with Google"
5. Complete the OAuth2 flow

## 4. OAuth2 Endpoints

Your application will have these OAuth2 endpoints:

- **Frontend Login**: http://localhost:4200/login
- **OAuth2 Callback**: http://localhost:4200/auth/callback
- **Backend OAuth2 Authorize**: http://localhost:8080/oauth2/authorize/google
- **Backend OAuth2 Callback**: http://localhost:8080/oauth2/callback/google

## 5. OAuth2 Flow

1. User clicks "Continue with Google" on login page
2. Browser redirects to Google's OAuth2 authorization server
3. User authenticates with Google
4. Google redirects back to: http://localhost:8080/oauth2/callback/google
5. Backend processes the OAuth2 response and generates JWT tokens
6. Backend redirects to frontend with tokens: http://localhost:4200/auth/callback?access_token=...&refresh_token=...
7. Frontend stores tokens and redirects to registration form

## 6. Troubleshooting

### Common Issues:

1. **"redirect_uri_mismatch" error**: 
   - Ensure redirect URIs in Google Cloud Console match exactly
   - Check for trailing slashes

2. **CORS errors**:
   - Verify CORS configuration in OAuth2Config.java
   - Check that frontend origin is allowed

3. **Authentication fails**:
   - Check backend logs for detailed error messages
   - Verify client ID and secret are correct

4. **Tokens not being stored**:
   - Check browser developer tools for JavaScript errors
   - Verify OAuth2Service is correctly handling the callback

### Backend Logs:
Enable debug logging by adding to application.properties:
```properties
logging.level.org.springframework.security.oauth2=DEBUG
```
