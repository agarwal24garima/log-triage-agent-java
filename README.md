# A log-triage AI agent in Java (ADK, Gemini, Cloud Logging)

You ask a question such as "What is going wrong with checkout in the last 30 minutes?".
The agent calls its one tool, `summarizeErrors`, which reads the service's recent errors
from Cloud Logging, groups them in plain Java, and gives Gemini a short list. Gemini
answers with: likely cause, evidence, confidence, next checks.

The agent is **read-only on purpose**: it has no tool that changes anything, and its
service account can only read logs and call Gemini.

## What is in the project

- `LogTriageAgent`: the agent, its instruction and the `summarizeErrors` tool
- `LogQueries`: the allow-list check, the 120-minute limit and the log filter
- `ErrorGrouper`: groups error lines by exception type, with counts and one example
- `CloudLoggingReader`: reads at most 200 entries from Cloud Logging
- `AgentCliRunner`: chat with the agent in the terminal
- `Dockerfile`: runs the agent with ADK's web UI on Cloud Run
- Unit tests for the grouping and the safety checks (no cloud account needed)

## What you need

- Java 21 and Maven 3.9+
- The `gcloud` CLI and a Google Cloud project with a Cloud Run service that writes errors
- A Gemini API key from Google AI Studio (for local runs)

## 1. Build and run the unit tests

```bash
mvn clean verify
```

If Maven cannot find a version, open `pom.xml` and set `adk.version` or
`google-cloud-libraries-bom.version` to the newest release.

## 2. Have some errors to look at

The agent reads errors of **Cloud Run services**. The easiest source is the demo service
from the Cloud Run article in this series, which has an endpoint that fails on purpose:
call it 10 to 20 times. Any Cloud Run service of yours that logs exceptions works too.

## 3. Run the agent on your laptop

The agent reads logs with your own Google login, and calls Gemini with an API key.

```bash
gcloud auth application-default login
export GOOGLE_CLOUD_PROJECT=your-project-id
export GOOGLE_API_KEY=your-gemini-api-key
# The services the agent is allowed to look at (comma separated)
export TRIAGE_ALLOWED_SERVICES=tuning-baseline,checkout

mvn -q compile exec:java -Dexec.mainClass="com.example.triage.AgentCliRunner"
```

Try:

```
You > What is going wrong with tuning-baseline in the last 30 minutes?
You > Look at the payments service
You > Check tuning-baseline for the last 500 minutes
You > quit
```

The second and third questions hit the guardrails: `payments` is not on the allow-list,
and 500 minutes is over the limit. The tool refuses before any log query runs.

Your Google account needs permission to read logs in the project (the Logs Viewer role).

### The dev web UI

```bash
mvn -q compile exec:java \
  -Dexec.mainClass="com.google.adk.web.AdkWebServer" \
  -Dexec.args="--adk.agents.source-dir=target --server.port=8080"
```

Open http://localhost:8080, pick `log_triage_agent`, and click a tool call to see exactly
what the model asked for and what the tool returned.

## 4. Deploy to Cloud Run (no API key)

On Cloud Run the agent runs as its own service account with exactly two roles, and calls
Gemini through Vertex AI.

```bash
export PROJECT_ID=your-project-id
export REGION=us-central1
gcloud config set project $PROJECT_ID

gcloud services enable run.googleapis.com cloudbuild.googleapis.com \
  artifactregistry.googleapis.com aiplatform.googleapis.com logging.googleapis.com

gcloud iam service-accounts create log-triage-agent
export SA=log-triage-agent@$PROJECT_ID.iam.gserviceaccount.com
gcloud projects add-iam-policy-binding $PROJECT_ID \
  --member="serviceAccount:$SA" --role="roles/logging.viewer"
gcloud projects add-iam-policy-binding $PROJECT_ID \
  --member="serviceAccount:$SA" --role="roles/aiplatform.user"

gcloud run deploy log-triage-agent \
  --source . \
  --region $REGION \
  --service-account $SA \
  --memory 1Gi \
  --set-env-vars "GOOGLE_GENAI_USE_VERTEXAI=TRUE,GOOGLE_CLOUD_PROJECT=$PROJECT_ID,GOOGLE_CLOUD_LOCATION=$REGION,TRIAGE_ALLOWED_SERVICES=tuning-baseline" \
  --no-allow-unauthenticated
```

Open the private service from your laptop:

```bash
gcloud run services proxy log-triage-agent --region $REGION --port 8081
```

Then open http://localhost:8081. The Dockerfile runs ADK's dev web UI so you can see the
agent working. For a real service, put your own API in front of the agent.

## Before you use something like this at work

- Keep an audit log of every question, tool call and answer.
- Remove personal data, tokens and secrets from log lines before they reach the model.
- Build a test set from past incidents and measure how often the agent finds the real cause.

## Clean up

```bash
gcloud run services delete log-triage-agent --region $REGION --quiet
gcloud iam service-accounts delete $SA --quiet
```