param(
    [string]$TokenEnvVar = 'GITHUB_PERSONAL_ACCESS_TOKEN'
)

if (-not (Get-Command npx -ErrorAction SilentlyContinue)) {
    Write-Error "npx not found. Install Node.js/npm to use MCP scripts."
    exit 1
}

$token = (Get-ChildItem env:$TokenEnvVar).Value
if (-not $token) {
    Write-Host "Environment variable $TokenEnvVar is not set."
    Write-Host "Please set it (example: setx $TokenEnvVar \"ghp_...\") and restart shell."
    exit 1
}

Write-Host "Starting GitHub MCP server using @modelcontextprotocol/server-github..."
Write-Host "Make sure the token has minimal read access to the repository." -ForegroundColor Yellow

npx -y @modelcontextprotocol/server-github
