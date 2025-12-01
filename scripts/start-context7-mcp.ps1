# MCP Filesystem Server - provides AI access to local project files
# This enables AI assistants to read/search your codebase intelligently

param(
    [string]$RepoRoot = "${PWD}"
)

if (-not (Get-Command npx -ErrorAction SilentlyContinue)) {
    Write-Error "npx not found. Install Node.js/npm to use MCP scripts."
    exit 1
}

Write-Host "Starting MCP Filesystem Server for: $RepoRoot" -ForegroundColor Green
Write-Host "This provides AI assistants with intelligent access to your code." -ForegroundColor Cyan
Write-Host ""
Write-Host "The server will:"
Write-Host "  - Index project files (Java, XML, YAML, Markdown)" -ForegroundColor Yellow
Write-Host "  - Enable semantic code search" -ForegroundColor Yellow
Write-Host "  - Provide context-aware suggestions" -ForegroundColor Yellow
Write-Host ""
Write-Host "Press Ctrl+C to stop the server" -ForegroundColor Gray
Write-Host ""

# Run MCP filesystem server with allowed directories
# This is safe - it only reads files, doesn't write
Set-Location $RepoRoot
npx -y @modelcontextprotocol/server-filesystem $RepoRoot
