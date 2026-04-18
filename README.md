# PDFutils

A Spring Boot web application for common PDF operations — encrypt, decrypt, merge, split, and inspect PDF files through a clean browser-based UI.

---

## Features

| Feature | Description |
|---|---|
| **Encrypt** | Add 128-bit AES password protection to any PDF |
| **Decrypt** | Remove password protection from a locked PDF |
| **Info** | Extract metadata: page count, file size, title, author, creation date, encryption status |
| **Merge** | Combine 2–10 unencrypted PDFs into a single document |
| **Split** | Extract a page range into one PDF, or split every page into separate files (downloaded as ZIP) |
| **Thumbnail preview** | First-page preview shown when you select or drop a file |
| **Drag & drop** | Drop a PDF onto any page instead of using the file picker |
| **Auto-delete** | Processed files are deleted from the server after the first download |

---

## Tech Stack

- **Java 21**
- **Spring Boot 4.0.5** — Spring Web MVC, Thymeleaf
- **Apache PDFBox 3.0.3** — all PDF operations
- **Bootstrap 5.1.3** + **Font Awesome 6** — UI
- **Lombok** — boilerplate reduction
- **JUnit 5** + Spring Boot Test — test suite

---

## Getting Started

### Prerequisites

- Java 21 or later
- No additional tools required — Maven wrapper is included

### Run

```bash
# Windows
mvnw spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Then open **http://localhost:8080** in your browser.

### Build a JAR

```bash
mvnw clean package
java -jar target/pdfutils-0.0.1-SNAPSHOT.jar
```

### Run Tests

```bash
mvnw test
```

---

## Project Structure

```
src/main/java/com/mycodethesaurus/pdfutils/
├── controller/
│   ├── PdfController.java        # Encrypt / decrypt + file download
│   ├── InfoController.java       # PDF metadata
│   ├── MergeController.java      # PDF merge
│   ├── SplitController.java      # PDF split
│   └── ThumbnailController.java  # First-page thumbnail API (POST /thumbnail)
├── service/
│   ├── PdfUtilsService.java      # Shared utilities: validation, file I/O
│   ├── InfoService.java
│   ├── MergeService.java
│   └── SplitService.java
├── dto/
│   ├── PdfProcessingResponse.java
│   └── PdfInfoResponse.java
└── exception/
    └── PdfProcessingException.java

src/main/resources/
├── application.yml
├── static/css/style.css
└── templates/
    ├── index.html        # Encrypt / Decrypt
    ├── info.html
    ├── merge.html
    ├── split.html
    ├── success.html
    └── fragments/
        ├── navbar.html
        └── dragdrop.html
```

---

## API Endpoints

| Method | Path | Description |
|---|---|---|
| `GET` | `/` | Encrypt / Decrypt form |
| `POST` | `/process` | Process encrypt or decrypt (HTML response) |
| `POST` | `/api/process` | Process encrypt or decrypt (JSON response) |
| `GET` | `/download/{filename}` | Download a processed file (deleted after serving) |
| `GET` | `/info` | PDF Info form |
| `POST` | `/info` | Extract PDF metadata |
| `GET` | `/merge` | Merge form |
| `POST` | `/merge` | Merge PDFs |
| `GET` | `/split` | Split form |
| `POST` | `/split` | Split PDF |
| `POST` | `/thumbnail` | Returns `{ "image": "<base64 PNG>" }` for first page |

### REST API example

```bash
curl -X POST http://localhost:8080/api/process \
  -F "file=@my.pdf" \
  -F "password=secret" \
  -F "operation=decrypt"
```

Response:

```json
{
  "success": true,
  "message": "PDF decrypted successfully",
  "originalFileName": "my.pdf",
  "processedFileName": "my_decrypted_20260418_120000.pdf",
  "filePath": "..."
}
```

---

## Configuration

Key settings in `application.yml`:

```yaml
spring:
  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB

app:
  pdf:
    max-file-size-mb: 50
    encryption:
      key-length: 128          # AES-128
    merge:
      max-files: 10
  downloads:
    path: src/main/resources/downloads
```

---

## License

This project is for personal / hobby use.
