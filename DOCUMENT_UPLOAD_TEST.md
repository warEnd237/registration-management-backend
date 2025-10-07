# Document Upload Flow - Testing Instructions

## Overview
This document describes how to test the presign/complete document upload flow with MinIO integration.

## Architecture
- **Frontend**: Uploads files directly to MinIO using presigned URLs (no backend proxy)
- **Backend**: Generates presigned URLs, verifies uploads, and manages document metadata
- **MinIO**: S3-compatible object storage running in Docker

## Prerequisites
- Docker Compose running with MinIO (port 9000/9001)
- PostgreSQL running (port 5432)
- Backend running (port 8080)
- Frontend running (port 4200 or dynamic port)

## Step-by-Step Testing

### 1. Start Infrastructure
```bash
cd infra
docker compose up -d
```

Verify MinIO is running:
- MinIO API: http://localhost:9000
- MinIO Console: http://localhost:9001
- Credentials: minioadmin/minioadmin

### 2. Start Backend
```bash
cd registration-management-backend/registration-management-backend
# Clean build and run
./mvnw clean install -DskipTests
java -jar target/registration-management-backend-0.0.1-SNAPSHOT.jar
```

Verify backend is running:
- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html

### 3. Start Frontend
```bash
cd registration-management-frontend
npm install
ng serve --configuration=local
```

### 4. Test Document Upload

1. **Navigate to Demo Uploader**
   - Open browser: http://localhost:4200/demo-uploader
   - You should see the Document Upload Demo page

2. **Upload a File**
   - Click "Upload a file" or drag and drop
   - Select a PDF or image file (< 10MB)
   - File preview should appear
   - Click "Upload Document" button

3. **Monitor Upload Progress**
   - Progress bar shows upload percentage
   - File is uploaded directly to MinIO (not through backend)
   
4. **Verify Upload Complete**
   - Status should change to "READY" (green badge)
   - Document ID is displayed
   - Upload appears in history

### 5. Verify in Database
```sql
-- Connect to PostgreSQL
psql -U postgres -d regdb

-- Check documents table
SELECT id, application_id, doc_type, file_name, status, s3_key 
FROM documents 
ORDER BY created_at DESC;
```

Expected result:
- Document with status 'READY'
- S3 key in format: `{applicationId}/{docType}/{uuid}.{extension}`

### 6. Verify in MinIO Console
1. Open MinIO Console: http://localhost:9001
2. Login: minioadmin/minioadmin
3. Browse to bucket: `registration-documents`
4. Navigate to: `demo-app-001/passport/`
5. File should be present with original extension

## API Endpoints

### 1. Generate Presigned URL
**Request:**
```bash
curl -X POST http://localhost:8080/api/v1/documents/presign \
  -H "Content-Type: application/json" \
  -d '{
    "applicationId": "demo-app-001",
    "docType": "passport",
    "fileName": "test.pdf",
    "contentType": "application/pdf",
    "size": 1024
  }'
```

**Response:**
```json
{
  "url": "http://localhost:9000/registration-documents/...",
  "fields": {},
  "expiresAt": "2025-10-05T22:00:00",
  "documentId": "uuid-here"
}
```

### 2. Upload File to MinIO
```bash
# Use the URL from presign response
curl -X PUT "{presigned_url}" \
  -H "Content-Type: application/pdf" \
  --data-binary @test.pdf
```

### 3. Complete Upload
```bash
curl -X POST http://localhost:8080/api/v1/documents/complete \
  -H "Content-Type: application/json" \
  -d '{
    "documentId": "uuid-from-presign",
    "checksum": "sha256-hash-here"
  }'
```

**Response:**
```json
{
  "id": "uuid-here",
  "applicationId": "demo-app-001",
  "status": "READY",
  "scanResult": "CLEAN"
}
```

### 4. Get Preview URL
```bash
curl -X GET http://localhost:8080/api/v1/documents/{documentId}/preview
```

**Response:**
```json
{
  "url": "http://localhost:9000/registration-documents/..."
}
```

## Troubleshooting

### MinIO Connection Issues
- Verify MinIO is running: `docker ps | grep minio`
- Check MinIO logs: `docker logs infra-minio-1`
- Ensure bucket exists: Check MinIO console

### Upload Fails
- Check browser console for errors
- Verify CORS settings in MinIO
- Check backend logs for presign errors
- Ensure file size < 10MB

### Database Issues
- Verify PostgreSQL is running
- Check credentials in application.properties
- Review backend logs for JPA errors

## ClamAV Integration (Future)

Currently, virus scanning returns a stubbed "CLEAN" result. To integrate real ClamAV:

1. Add ClamAV to docker-compose.yml
2. Modify `DocumentService.performVirusScan()` method
3. Add ClamAV client dependency
4. Configure ClamAV endpoint in application.properties

Stub location: `DocumentService.java:186-192`

## Files Changed Summary

### Backend
- `pom.xml` - Added MinIO, AWS SDK, commons-codec dependencies
- `Document.java` - JPA entity for documents
- `DocumentVersion.java` - JPA entity for document versions
- `DocumentRepository.java` - Repository interface
- `DocumentController.java` - REST endpoints
- `DocumentService.java` - Business logic
- `MinioConfig.java` - MinIO configuration
- `PresignRequest/Response.java` - DTOs
- `CompleteUploadRequest.java` - DTO
- `DocumentControllerTest.java` - Unit tests
- `application.properties` - MinIO configuration

### Frontend
- `document.service.ts` - Document upload service
- `file-uploader.component.ts` - Reusable upload component
- `demo-uploader.component.ts` - Demo page
- `app.routes.ts` - Added demo route

## Expected Behavior

1. File selection shows preview (image/PDF icon)
2. Upload progress bar shows real-time progress
3. Direct upload to MinIO (no backend proxy)
4. SHA-256 checksum calculated in browser
5. Backend verifies file exists and checksum matches
6. Document status changes to READY
7. Upload appears in history with green badge
