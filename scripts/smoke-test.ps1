$baseUrl = "http://localhost:8080/api/v1/limited/messages"
$headers = @{ "X-API-KEY" = "client-key-123" }

Write-Host "Sending 20 rapid requests to verify rate limiting..."
for ($i = 1; $i -le 20; $i++) {
    try {
        $response = Invoke-WebRequest -Uri $baseUrl -Headers $headers -Method GET -ErrorAction Stop
        Write-Host "$i -> $($response.StatusCode) remaining=$($response.Headers['X-RateLimit-Remaining'])"
    } catch {
        $statusCode = $_.Exception.Response.StatusCode.value__
        Write-Host "$i -> $statusCode"
    }
}

