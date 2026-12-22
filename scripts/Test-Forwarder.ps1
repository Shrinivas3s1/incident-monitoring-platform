# Offline smoke test. Run in its own PowerShell process.
$ErrorActionPreference = 'Stop'
$sent = [Collections.Generic.List[object]]::new()
function docker {
    $global:LASTEXITCODE = 0
    switch ($args[0]) {
        inspect { 'true' }
        logs {
            'INFO starting'
            'error lowercase'
            'ERRORS plural'
            'ERROR booking demo 1'
            'ERROR booking demo 2'
            'ERROR booking demo 3'
        }
        default { throw "Unexpected docker operation" }
    }
}
function Invoke-FakeAws {
    $global:LASTEXITCODE = 0
    switch ($args[1]) {
        'get-caller-identity' { }
        'describe-stacks' { '/incident-monitor/test/application' }
        'create-log-stream' { }
        'put-log-events' {
            $path = $args[3].Substring(7)
            $sent.Add((Get-Content -Raw -LiteralPath $path | ConvertFrom-Json))
            '{}'
        }
        default { throw "Unexpected AWS operation" }
    }
}
$forward = Join-Path $PSScriptRoot 'Forward-RideFlowBookingErrors.ps1'
& $forward -DryRun -AwsCliPath 'No-Aws-Allowed'
& $forward -AwsCliPath Invoke-FakeAws -StackName test -MaxEvents 2
& $forward -AwsCliPath Invoke-FakeAws
if ($sent.Count -ne 3 -or $sent[0].logGroupName -ne '/incident-monitor/test/application' -or
    $sent[1].logEvents[0].message -ne 'ERROR booking demo 2' -or
    $sent[2].logGroupName -ne '/incident-monitor/manual/application' -or
    $sent[2].logEvents[0].message -ne 'ERROR booking demo 1') { throw 'Forwarder test failed' }
'PASS - simulated Docker and AWS only'
