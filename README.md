# Incident Monitoring Platform

**[Start here to connect RideFlow Booking Service](RIDEFLOW.md)** · [ChatGPT handoff](AGENTS.md) · [Offline test](scripts/Test-Forwarder.ps1) · [Optional local dashboard](local-dashboard/README.md)

This Java 17 and Spring Boot demo watches one CloudWatch Logs group and emails a short incident alert when matching errors arrive.

```text
Application logs → CloudWatch subscription filter → Spring Boot Lambda → SNS → email
```

The SAM template creates a demo log group and forwards entries that match the case-sensitive term `ERROR`. CloudWatch sends matching entries in a compressed batch. The Lambda opens the batch, counts the events, and publishes one SNS message with the count, log group, and stream. The team reads the original messages in CloudWatch. The Lambda ignores CloudWatch control messages.

## Spring Boot code

- `IncidentMonitorApplication` starts Spring Boot without a web server and configures the SNS publisher.
- `IncidentAlertHandler` is the AWS Lambda entry point. It starts Spring Boot when Lambda creates the handler and reuses the processor for subsequent invocations.
- `IncidentAlertProcessor` is the Spring service that opens the CloudWatch batch and sends the summary through the publisher.

Maven packages the application and its dependencies under `target/lambda/lib` for Lambda to load.

## Build and deploy

Use JDK 17 or newer, Maven 3.9 or newer, AWS CLI v2, and the AWS SAM CLI. The commands below use PowerShell. Sign in to an AWS sandbox account with permission to deploy CloudFormation stacks containing Lambda, IAM roles, CloudWatch Logs, and SNS resources. SAM also needs S3 access to upload the package.

```powershell
aws sts get-caller-identity
mvn clean package
sam validate --template-file template.yaml
sam deploy --guided --template-file template.yaml
```

In the guided prompts, use `incident-monitor` for the stack name, choose your AWS region, and enter your own email address for `AlertEmail`. Allow SAM to create the function's IAM role. After deployment, open the AWS SNS confirmation email and confirm the subscription.

## Send a test incident

Run these commands in the deployment's AWS profile and region. Change the stack name if you chose a different one.

```powershell
$stack = 'incident-monitor'
$group = aws cloudformation describe-stacks --stack-name $stack --query 'Stacks[0].Outputs[?OutputKey==`ApplicationLogGroup`].OutputValue | [0]' --output text
$stream = 'demo-' + [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
aws logs create-log-stream --log-group-name $group --log-stream-name $stream
$timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
aws logs put-log-events --log-group-name $group --log-stream-name $stream --log-events "timestamp=$timestamp,message=ERROR demo checkout timed out"
```

Look for the **Incident alert: application errors** email. If it does not arrive, check that the SNS subscription is confirmed and inspect the Lambda log group listed in the stack's `AlertLogGroup` output. Using the same log stream, send a message beginning with `INFO` and expect no alert.

To monitor a backend with this demo, send its logs to the application log group shown in the stack outputs. The demo summarizes matches per delivered batch. A retried batch can result in a duplicate email.

## Clean up

```powershell
sam delete --stack-name incident-monitor
```

Use the same region and AWS profile you used to deploy. This deletes the demo stack and its log groups.

## Interview walkthrough

CloudWatch collects and filters the application logs. Lambda turns a batch of matching errors into an alert with enough detail to find the logs. SNS delivers the alert to the confirmed recipient. To discuss impact, measure the time between writing the test error and receiving the email. A claim about reduced incident response time requires a measured before-and-after baseline.

[CloudWatch subscription filters](https://docs.aws.amazon.com/AmazonCloudWatch/latest/logs/SubscriptionFilters.html) · [Deploy Java Lambda packages](https://docs.aws.amazon.com/lambda/latest/dg/java-package.html) · [Deploy with SAM](https://docs.aws.amazon.com/serverless-application-model/latest/developerguide/sam-cli-command-reference-sam-deploy.html) · [SNS email subscriptions](https://docs.aws.amazon.com/sns/latest/dg/sns-email-notifications.html)
