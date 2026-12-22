# Connect RideFlow Booking Service to AWS

Use this from PowerShell 7 on the laptop running RideFlow. A second laptop can use the same AWS destination, but its Docker logs come from its own Docker engine. Run only one forwarder per source to avoid duplicate alerts.

    rideflow-booking-service -> Docker console -> host PowerShell script
    -> CloudWatch application log group -> ERROR subscription
    -> Java 17 Lambda -> SNS -> confirmed email address

RideFlow does not need AWS credentials. The script runs outside Docker and uses your local AWS CLI profile. Prometheus, Alloy and Loki are independent. The optional local-dashboard project expects JSON and does not receive these alerts.

## 1. Get both projects

Install Git, Docker Desktop with Compose, PowerShell 7 and AWS CLI v2. Sign in to GitHub with access to the private monitor repository. Run from a parent folder. Skip cloning any repository already present.

~~~powershell
git clone https://github.com/Shrinivas3s1/rideflow.git
git clone https://github.com/Shrinivas3s1/incident-monitoring-platform.git
cd rideflow
~~~

Follow [RideFlow fresh laptop setup](https://github.com/Shrinivas3s1/rideflow#fresh-laptop-setup) to create a local .env on a fresh machine. Keep any existing .env. Use test data only.

~~~powershell
docker compose up -d --build
docker compose ps booking-service
docker inspect --format '{{.State.Running}}' rideflow-booking-service
cd ../incident-monitoring-platform
pwsh -NoProfile -File ./scripts/Test-Forwarder.ps1
~~~

Expect true from inspect and PASS from the offline test. That test simulates both commands. It never writes to AWS. To preview the next real error locally, run the following, then perform a test action in RideFlow. Press Ctrl+C if no error occurs.

~~~powershell
./scripts/Forward-RideFlowBookingErrors.ps1 -DryRun
~~~

## 2. Choose one AWS destination

Use a sandbox. Cloud resources, ingestion and notifications can cost money. Configure an authorized profile locally with AWS CLI, for example via aws configure sso and aws sso login for an SSO profile. Never paste access keys into chat or Git. Set the following in this terminal and check the account before writing anything.

~~~powershell
$env:AWS_PROFILE = 'default'   # replace with your configured profile
$env:AWS_REGION = 'ap-southeast-2'
aws sts get-caller-identity
~~~

**A. Reuse the original manual setup.** This assumes the group and its Lambda subscription already exist in that account and region.

~~~powershell
$group = '/incident-monitor/manual/application'
~~~

**B. Use a SAM deployment.** If the stack already exists, skip deployment. Otherwise install Maven 3.9+, JDK 17 and AWS SAM CLI. Follow the [root build instructions](README.md#build-and-deploy) from this folder, set stack name incident-monitor, select the same region and confirm the SNS email. Then read the actual group from CloudFormation.

~~~powershell
$stack = 'incident-monitor'
$group = aws cloudformation describe-stacks --stack-name $stack --query 'Stacks[0].Outputs[?OutputKey==`ApplicationLogGroup`].OutputValue | [0]' --output text
if ($LASTEXITCODE -ne 0 -or !$group -or $group -eq 'None') { throw 'Check the stack, profile and region' }
~~~

**For either option**, verify the application group has a filter matching ERROR pointing to the intended Lambda. An empty filter list means the logs can arrive without triggering an alert. Do not send application events to /aws/lambda/... which holds the function's own logs.

~~~powershell
$group
aws logs describe-subscription-filters --log-group-name $group --query 'subscriptionFilters[].[filterPattern,destinationArn]'
~~~

The writer needs logs:CreateLogStream and logs:PutLogEvents on the chosen group's streams. Stack discovery needs cloudformation:DescribeStacks. Inspection also uses logs:DescribeSubscriptionFilters and logs:FilterLogEvents. Deployment requires separate permissions.

## 3. Forward one new booking error

Review the preview first. The script sends the whole matching line, truncated after 32,768 characters. It does no redaction. Use synthetic data and ensure logs contain no tokens, personal or payment details.

~~~powershell
./scripts/Forward-RideFlowBookingErrors.ps1 -Profile $env:AWS_PROFILE -Region $env:AWS_REGION -LogGroup $group -MaxEvents 1
~~~

For SAM you can replace **-LogGroup $group** with **-StackName $stack**. Use **-Container** to override the Docker name or **-AwsCliPath** for a custom AWS executable. Keep this terminal open. It creates a stream starting with rideflow-booking- and listens only to new uppercase ERROR lines. Old logs and stack trace continuation lines without ERROR are skipped. Each accepted line is timestamped at forwarding time. After the limit, rerun to watch again. No persistent buffer or replay is provided.

In another terminal check the source with **docker logs --follow --tail 0 rideflow-booking-service**. Reproduce a known safe error in a local test booking. An HTTP 400 or rejected booking might produce no ERROR. Avoid breaking the database or making real payments to trigger a test.

## 4. Verify each step

After the script reports a send, run in the original terminal:

~~~powershell
aws logs tail $group --since 10m --log-stream-name-prefix rideflow-booking-
~~~

- No matching Docker line? Check container name, timing and log level. Restart the watcher if the container restarted.
- Docker shows ERROR but CloudWatch is empty? Check profile, region, stream name, permissions and script errors. Preview mode never uploads.
- CloudWatch has the message but email is missing? Check the subscription destination and Lambda invocation errors. Inspect the stack's AlertLogGroup, SNS publish permission, confirmed subscription and spam folder. Delivery can take time. An email summarizes a batch, so counts may differ from email totals.
- No real error available? The [synthetic test](README.md#send-a-test-incident) exercises CloudWatch through email. For manual mode keep the existing $group and start at the $stream line. This sends a real test alert and bypasses Docker. The included console test JSON invokes Lambda directly if used in its console and also can send an email.

Stop with Ctrl+C. Stopping the script leaves AWS resources running. Only delete a disposable stack you own. Never delete a shared manual group as cleanup.

## Prompt for ChatGPT on another laptop

> Read AGENTS.md and RIDEFLOW.md in incident-monitoring-platform and the sibling rideflow/compose.yaml. Help me connect the local Booking Service to CloudWatch. Start with the offline test and read-only checks. Show me the selected container, region, log group and filter. Reuse the existing destination if available. Ask before deploying or sending a test event. Verify each hop separately and say which checks are still unverified.
