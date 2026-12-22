# Incident Monitoring Platform

A Java 17 incident monitoring application for JSON backend logs. The Spring Boot web app provides a dashboard, REST API, H2 persistence, and incident resolution. The AWS Lambda path analyzes CloudWatch log subscriptions and sends alerts through Amazon SNS. The project uses no Python.

## Project layout

- `src/main/java/.../LogAnalyzer.java` — extracts incidents from newline-delimited JSON logs.
- `IncidentApi.java` / `IncidentRepository.java` — REST API and incident persistence.
- `src/main/resources/static/index.html` — dashboard for ingesting logs and resolving incidents.
- `LambdaHandler.java` — Lambda entry point for CloudWatch Logs subscription events and simple replay payloads.
- `SnsNotifier.java` — publishes incident notifications to SNS.
- `template.yaml` — AWS SAM stack for the Lambda, SNS topic, and log subscription.
- `sample-logs/backend.log` — sample data for local execution.

## Run locally

Requirements: JDK 17+ and Maven.

```sh
mvn spring-boot:run
```

Open `http://localhost:8080`. The dashboard uses the local H2 file database under `./data`. To import the included example from the project root:

```sh
curl -X POST http://localhost:8080/api/incidents/ingest -H "Content-Type: application/json" --data-binary '{"logs":"{\"timestamp\":\"2026-12-16T09:31:22Z\",\"level\":\"ERROR\",\"service\":\"payments-api\",\"message\":\"Provider timed out\"}"}'
```

The API also supports `GET /api/incidents`, `GET /api/incidents/summary`, and `PATCH /api/incidents/{id}/resolve`.

Build the deployable Java artifact with `mvn package`. The command-line sample runner is still available with `java -cp target/incident-monitor-1.0.0.jar com.example.incident.App sample-logs/backend.log`.

To publish from your local AWS credentials, set `SNS_TOPIC_ARN` and add `--publish`:

```sh
export SNS_TOPIC_ARN=arn:aws:sns:REGION:ACCOUNT_ID:TOPIC
java -jar target/incident-monitor-1.0.0.jar sample-logs/backend.log --publish
```

PowerShell: `$env:SNS_TOPIC_ARN="arn:aws:sns:REGION:ACCOUNT_ID:TOPIC"`.

## Deploy to AWS

1. Replace `team@example.com` in `template.yaml` with the team's email address.
2. Set `LogGroupName` to the existing backend CloudWatch log group. The source logs should be one JSON object per line with `level`, `service`, and `message` fields.
3. Install/configure AWS SAM CLI and AWS credentials. Package the Lambda artifact with `mvn package`, then run:

```sh
mvn package
sam deploy --guided
```

4. Confirm the SNS email subscription from the inbox. The stack creates a CloudWatch Logs subscription filter for `ERROR` and `CRITICAL` events and grants Lambda permission to publish to its topic.

## Operational notes

Use structured logs and keep secrets and personal data out of log messages. Check Lambda metrics, CloudWatch errors/throttles, and SNS delivery status when alerts stop. Set a CloudWatch retention policy on the source log group. Tune the filter and severity policy to reduce noisy alerts. The stated 40% response-time improvement is a project outcome claim and should be measured against your team's baseline before reporting it as a verified result.

## Interview walkthrough

Explain the flow as: structured log ingestion → severity analysis → incident record in H2 (local demo) → dashboard/API for triage → resolve action. In AWS, CloudWatch Logs invokes Lambda and Lambda publishes to SNS. Discuss production upgrades such as DynamoDB/RDS, authentication, deduplication, retries/dead-letter queues, and metrics. This sample uses H2 and has no authentication, so present it as a demo rather than a production deployment.
