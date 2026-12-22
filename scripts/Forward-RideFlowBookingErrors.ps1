[CmdletBinding(DefaultParameterSetName='ByGroup')]
param(
    [string]$AwsCliPath = 'aws',
    [string]$Profile = 'default',
    [string]$Container = 'rideflow-booking-service',
    [string]$Region = 'ap-southeast-2',
    [Parameter(ParameterSetName='ByGroup')]
    [ValidateNotNullOrEmpty()]
    [string]$LogGroup = '/incident-monitor/manual/application',
    [Parameter(Mandatory,ParameterSetName='ByStack')]
    [ValidateNotNullOrEmpty()]
    [string]$StackName,
    [switch]$DryRun,
    [ValidateRange(1, 10000)]
    [int]$MaxEvents = 1
)

$ErrorActionPreference = 'Stop'
$logStream = 'rideflow-booking-' + [DateTime]::UtcNow.ToString('yyyyMMdd-HHmmss-fff')
$awsOptions = @('--profile', $Profile, '--region', $region, '--no-cli-pager')

if ((& docker inspect --format '{{.State.Running}}' $container) -ne 'true' -or $LASTEXITCODE -ne 0) {
    throw "The Docker container $container must be running."
}

if (!$DryRun) {
    & $AwsCliPath sts get-caller-identity @awsOptions | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "AWS sign-in failed for profile '$Profile'."
    }

    if ($StackName) {
        $logGroup = & $AwsCliPath cloudformation describe-stacks --stack-name $StackName --query 'Stacks[0].Outputs[?OutputKey==`ApplicationLogGroup`].OutputValue | [0]' --output text @awsOptions
        if ($LASTEXITCODE -ne 0 -or !$logGroup -or $logGroup -eq 'None') {
            throw "Cannot resolve ApplicationLogGroup from $StackName."
        }
    }
    Write-Host "Destination $Region $logGroup $logStream"
    & $AwsCliPath logs create-log-stream --log-group-name $logGroup --log-stream-name $logStream @awsOptions
    if ($LASTEXITCODE -ne 0) {
        throw "Could not create a log stream in $logGroup. Check the AWS account and logging permissions."
    }

}

$requestFile = [System.IO.Path]::GetTempFileName()
try {
    Write-Host "Watching new ERROR lines from $container. This run will handle up to $MaxEvents lines. Press Ctrl+C to stop."
    & docker logs --follow --tail 0 --timestamps $container 2>&1 |
        ForEach-Object { $_.ToString() } |
        Where-Object { $_ -cmatch '\bERROR\b' } |
        Select-Object -First $MaxEvents |
        ForEach-Object {
            $message = $_
            if ($message.Length -gt 32768) {
                $message = $message.Substring(0, 32768) + ' [truncated]'
            }

            if ($DryRun) {
                Write-Host "Preview only - $message"
                return
            }
            $requestJson = @{
                logGroupName = $logGroup
                logStreamName = $logStream
                logEvents = @(@{
                    timestamp = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
                    message = $message
                })
            } | ConvertTo-Json -Depth 4 -Compress
            [System.IO.File]::WriteAllText($requestFile, $requestJson)

            $reply = & $AwsCliPath logs put-log-events --cli-input-json "file://$requestFile" @awsOptions --output json
            if ($LASTEXITCODE -ne 0 -or ($reply | ConvertFrom-Json).rejectedLogEventsInfo) {
                throw "CloudWatch rejected the log event for $logStream."
            }
            Write-Host "Sent one booking service error to $logStream."
        }
} finally {
    Remove-Item -LiteralPath $requestFile -ErrorAction SilentlyContinue
}
