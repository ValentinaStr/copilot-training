param(
    [string]$RepoRoot = "${PWD}"
)

if (-not (Get-Command npx -ErrorAction SilentlyContinue)) {
    Write-Error "npx not found. Install Node.js/npm to use MCP scripts."
    exit 1
}

Write-Host "Starting Context7 MCP server in repo root: $RepoRoot"
Push-Location $RepoRoot

try {
    # Run npx in foreground so logs are visible; run in background from calling shell if desired
    npx -y @context7/mcp-server
} finally {
    Pop-Location
}
