# AI Job Search Agent

A Spring Boot application that searches for jobs matching your resume and drafts an application email for each one, using RAG and LLM tool calling.

## Features

- Loads resume PDFs into Pinecone
- Searches live job postings through the JSearch API
- Drafts a tailored email for each job from resume extracts
- Returns structured JSON and shows it in a web UI

## How it works

```mermaid
flowchart TD
    R[Resume PDF] --> P[(Pinecone)]
    U[Web UI] --> C[REST API]
    C --> S[JobSearchService]
    P --> S
    S --> L[LLM]
    L --> J[search_jobs tool]
    J --> A[JSearch API]
    L --> E[draft_email tool]
    P --> E
    L --> U
```

## Tech stack

Java 17, Spring Boot 4.2, Spring AI, OpenAI, Pinecone, JSearch (OpenWeb Ninja), HTML, CSS and JavaScript

## Prerequisites

- JDK 17 or later and Maven
- API keys for OpenAI, Pinecone and OpenWeb Ninja

## Setup

### 1. Clone

```bash
git clone <your-repository-url>
cd job-search-agent
```

### 2. Add API keys

```bash
cp .env.example .env
```

Fill in `.env`. It is ignored by Git.

### 3. Create the Pinecone index

The application needs a classic vector index (not a document-schema index) with 1024 dimensions.

```bash
set -a; source .env; set +a

curl -X POST "https://api.pinecone.io/indexes" \
  -H "Api-Key: $PINECONE_API_KEY" \
  -H "Content-Type: application/json" \
  -H "X-Pinecone-Api-Version: 2026-04" \
  -d '{"name":"resume-vectors","dimension":1024,"metric":"cosine",
       "spec":{"serverless":{"cloud":"aws","region":"us-east-1"}}}'
```

### 4. Add your resume

Put the PDF in `src/main/resources/resume/`. This folder is ignored by Git.

### 5. Run

```bash
mvn spring-boot:run
```

Open http://localhost:8080, click **Load resume**, then **Search jobs**.

## API

| Method | Path | Body |
|---|---|---|
| POST | `/api/v1/load-resume` | none |
| POST | `/api/v1/query` | `{"query": "..."}` |

```bash
curl -X POST http://localhost:8080/api/v1/query \
  -H "Content-Type: application/json" \
  -d '{"query":"Find 3 Java developer jobs in Pune posted in the last 3 days"}'
```

Response:

```json
{
  "jobs": [
    {
      "jobTitle": "...",
      "companyName": "...",
      "email": null,
      "postDate": "...",
      "applyLink": "...",
      "whyItMatches": "...",
      "emailDraft": "..."
    }
  ],
  "note": null
}
```

## Limitations

- Many listings have no contact email, and an extracted address may not be a recruiter's.
- Generated emails can contain mistakes. Review them and attach your resume before sending.
- With several resumes, searches can mix content between them.
- Removed or shortened resumes can leave old vectors in Pinecone.
- There is no authentication, so the app listens on localhost only.

## Privacy

Resume text is sent to OpenAI and stored in Pinecone.

## Planned

- Tailored resume per job
- Filtering by resume
- Relevance evaluation on a labelled job set
- Need not to include such result which are already part of applied list
- Answer should be shown in live generated output format
- Do spam filters on jobs
