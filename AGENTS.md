# RideFlow integration handoff

Start with [RIDEFLOW.md](RIDEFLOW.md). The paired source is https://github.com/Shrinivas3s1/rideflow on main. Inspect its compose.yaml for booking-service and container_name. The host script scripts/Forward-RideFlowBookingErrors.ps1 follows Docker console output. No Java changes or Loki integration are required.

Run pwsh -NoProfile -File ./scripts/Test-Forwarder.ps1 first. Run mvn clean package at the repository root for the Lambda, then use template.yaml here. The local-dashboard folder is an independent older JSON demo with its own template. Do not deploy it for this flow.

Check the active account and region locally. The manual group /incident-monitor/manual/application in ap-southeast-2 and the stack output ApplicationLogGroup are alternatives. Verify the subscription before choosing. Do not commit credentials, local data or real logs. Use a sandbox and obtain authorization for deployment, live forwarding or test alerts. Report offline tests separately from observed CloudWatch ingestion, Lambda execution and email delivery.
