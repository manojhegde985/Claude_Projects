# Claude Ask

A Spring Boot app that answers questions with Claude and can answer from files in the `notes/` folder using retrieval-augmented generation (RAG).

## Features

- Spring Boot
- Claude Messages API
- Tool use for order status and cancellation
- RAG over `.md`, `.txt`, and `.pdf` files
- H2 database with Spring Data JPA

## Run

Requires Java 17 or later. Set your Anthropic API key, then start the app from the project directory:

```powershell
$env:ANTHROPIC_API_KEY = "your-api-key"
.\gradlew.bat bootRun
```

On macOS or Linux:

```bash
export ANTHROPIC_API_KEY="your-api-key"
./gradlew bootRun
```

The server starts at `http://localhost:8080`. Keep the API key in an environment variable; do not commit it to the repository.

## Example requests

Ask Claude a general question:

```powershell
Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/ask" `
  -ContentType "application/json" `
  -Body '{"question":"What is a Spring Boot starter?"}'
```

```bash
curl -X POST http://localhost:8080/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"What is a Spring Boot starter?"}'
```

Ask a question based on the supported `.md`, `.txt`, or `.pdf` files in `notes/`:

```powershell
Invoke-RestMethod -Method Post `
  -Uri "http://localhost:8080/rag/ask" `
  -ContentType "application/json" `
  -Body '{"question":"Which AWS storage can be shared by many EC2 instances?"}'
```

```bash
curl -X POST http://localhost:8080/rag/ask \
  -H "Content-Type: application/json" \
  -d '{"question":"Which AWS storage can be shared by many EC2 instances?"}'
```
