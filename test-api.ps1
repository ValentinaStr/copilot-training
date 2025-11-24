# Currency Exchange Service API Test Script

param(
    [string]$Username = "admin",
    [string]$Password = "password",
    [string]$Endpoint = "/api/v1/currencies"
)

Write-Host "=== Currency Exchange Service API Test ===" -ForegroundColor Cyan
Write-Host "Authenticating as: $Username" -ForegroundColor Yellow

# Create session
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession

# Get login page with CSRF token
$loginPage = Invoke-WebRequest -Uri "http://localhost:8080/login" -SessionVariable session
$csrfToken = ($loginPage.InputFields | Where-Object {$_.name -eq '_csrf'}).value

# Login
$null = Invoke-WebRequest -Uri "http://localhost:8080/login" `
    -Method POST `
    -Body "username=$Username&password=$Password&_csrf=$csrfToken" `
    -ContentType "application/x-www-form-urlencoded" `
    -WebSession $session `
    -MaximumRedirection 0 `
    -ErrorAction SilentlyContinue

Write-Host "Authenticated successfully!" -ForegroundColor Green

# Make API request
Write-Host "`nRequesting: $Endpoint" -ForegroundColor Yellow
$response = Invoke-WebRequest -Uri "http://localhost:8080$Endpoint" -WebSession $session

Write-Host "`nResponse:" -ForegroundColor Cyan
$response.Content | ConvertFrom-Json | ConvertTo-Json -Depth 5

Write-Host "`n=== Available Endpoints ===" -ForegroundColor Cyan
Write-Host "GET  /api/v1/currencies               - List all currencies"
Write-Host "POST /api/v1/currencies               - Create currency (ADMIN only)"
Write-Host "GET  /api/v1/currencies/exchange-rates - Convert amount"
Write-Host "GET  /api/v1/currencies/trends         - Get trend (PREMIUM_USER/ADMIN)"
Write-Host "POST /api/v1/currencies/refresh        - Refresh rates (ADMIN only)"
Write-Host "`nExamples:"
Write-Host "  .\test-api.ps1 -Endpoint '/api/v1/currencies/exchange-rates?amount=100&from=USD&to=EUR'"
Write-Host "  .\test-api.ps1 -Username premium -Endpoint '/api/v1/currencies/trends?from=USD&to=EUR&period=1D'"
