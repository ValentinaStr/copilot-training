# Cleanup Script - Currency Exchange Service
# Removes build artifacts and closes excess terminals

Write-Host "=== Cleanup Script ===" -ForegroundColor Cyan

# 1. Clean Maven target directory
if (Test-Path "target") {
    Write-Host "Removing target/ directory..." -ForegroundColor Yellow
    Remove-Item -Path "target" -Recurse -Force -ErrorAction SilentlyContinue
    Write-Host "✓ target/ removed" -ForegroundColor Green
} else {
    Write-Host "✓ target/ already clean" -ForegroundColor Green
}

# 2. Remove log files
Write-Host "`nCleaning log files..." -ForegroundColor Yellow
$logFiles = Get-ChildItem -Path . -Filter "*.log" -Recurse -File
if ($logFiles.Count -gt 0) {
    $logFiles | Remove-Item -Force -ErrorAction SilentlyContinue
    Write-Host "✓ Removed $($logFiles.Count) log file(s)" -ForegroundColor Green
} else {
    Write-Host "✓ No log files found" -ForegroundColor Green
}

# 3. Remove dump files
Write-Host "`nCleaning dump files..." -ForegroundColor Yellow
$dumpFiles = Get-ChildItem -Path . -Filter "*.dump*" -Recurse -File
if ($dumpFiles.Count -gt 0) {
    $dumpFiles | Remove-Item -Force -ErrorAction SilentlyContinue
    Write-Host "✓ Removed $($dumpFiles.Count) dump file(s)" -ForegroundColor Green
} else {
    Write-Host "✓ No dump files found" -ForegroundColor Green
}

# 4. Run Maven clean (if available)
if (Get-Command mvn -ErrorAction SilentlyContinue) {
    Write-Host "`nRunning 'mvn clean'..." -ForegroundColor Yellow
    mvn clean -q
    Write-Host "✓ Maven clean complete" -ForegroundColor Green
} else {
    Write-Host "⚠ Maven not found, skipping 'mvn clean'" -ForegroundColor Yellow
}

# 5. Summary
Write-Host "`n=== Cleanup Complete ===" -ForegroundColor Cyan
Write-Host "To further reduce token usage:" -ForegroundColor White
Write-Host "  1. Close unused terminal windows in VS Code" -ForegroundColor Gray
Write-Host "  2. Close large log files in the editor" -ForegroundColor Gray
Write-Host "  3. Restart VS Code to apply .vscodeignore changes" -ForegroundColor Gray
Write-Host "`nCurrent terminal count: $(Get-Process -Name pwsh -ErrorAction SilentlyContinue | Measure-Object | Select-Object -ExpandProperty Count)" -ForegroundColor Cyan
