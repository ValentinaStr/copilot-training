param(
    [string]$ProjectPath = '.',
    [string]$OutputFile = 'mcp-index.json',
    [int]$SnippetLength = 200
)

Write-Output "Indexing project path: $ProjectPath -> output: $OutputFile"

# File extensions to include in the index
$includes = @('*.java','*.kt','*.groovy','*.xml','*.yml','*.yaml','*.properties','*.md','*.js','*.ts')

# Gather files (silently continue on errors)
$files = Get-ChildItem -Path $ProjectPath -Recurse -File -Include $includes -ErrorAction SilentlyContinue

$index = @()

foreach ($file in $files) {
    try {
        $content = Get-Content -Path $file.FullName -Raw -ErrorAction Stop
    } catch {
        $content = ''
    }

    if ([string]::IsNullOrEmpty($content)) {
        $snippet = ''
    } else {
        if ($content.Length -gt $SnippetLength) { 
            $snippet = $content.Substring(0, $SnippetLength) 
        } else { 
            $snippet = $content 
        }
    }

    $index += [PSCustomObject]@{
        Path = $file.FullName
        Name = $file.Name
        Size = $file.Length
        Snippet = $snippet
    }
}

# Write JSON output
$json = $index | ConvertTo-Json -Depth 5 -Compress
$outputPath = Join-Path (Get-Location) $OutputFile
[System.IO.File]::WriteAllText($outputPath, $json, [System.Text.Encoding]::UTF8)

Write-Output "Index created: $OutputFile"
Write-Output "First 5 entries:"
$index | Select-Object -First 5 | Format-Table -AutoSize
