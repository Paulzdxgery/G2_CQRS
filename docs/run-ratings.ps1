param(
    [Parameter(Mandatory)][long]$ScreeningId,
    [Parameter(Mandatory)][long]$CustomerId,
    [Parameter(Mandatory)][long]$MovieId,
    [string]$Api = 'http://127.0.0.1:18080/api'
)
$ErrorActionPreference = 'Stop'
$status = Invoke-RestMethod "$Api/administration/synchronization/status"
$status | Format-List
$recordPath = Join-Path $PSScriptRoot ("evidence/ratings-" + (Get-Date -Format yyyyMMdd-HHmmss) + ".csv")
New-Item -ItemType Directory -Force (Split-Path $recordPath) | Out-Null
foreach ($sequence in 1..20) {
    $stars = 1 + (($sequence - 1) % 5)
    $body = @{screeningId=$ScreeningId; customerId=$CustomerId; stars=$stars} | ConvertTo-Json
    $started = [DateTimeOffset]::Now
    $timer = [Diagnostics.Stopwatch]::StartNew()
    $response = Invoke-WebRequest -UseBasicParsing -Method Post -Uri "$Api/movie-ratings" -ContentType application/json -Body $body
    $timer.Stop()
    $summary = Invoke-RestMethod "$Api/movies/$MovieId/rating"
    $row = [pscustomobject]@{
        time=$started.ToString('o')
        sequence=$sequence
        mode=$status.mode
        delayMilliseconds=$status.artificialDelayMilliseconds
        screening=$ScreeningId
        movie=$MovieId
        customer=$CustomerId
        stars=$stars
        httpStatus=$response.StatusCode
        httpMilliseconds=$timer.ElapsedMilliseconds
        ratingId=($response.Content | ConvertFrom-Json).movieRatingId
        redisAverage=$summary.average
        redisCount=$summary.count
    }
    $row | Export-Csv -Append -NoTypeInformation -Path $recordPath
    $row | Format-Table -AutoSize
}
Write-Output $recordPath
