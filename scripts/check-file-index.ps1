$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Push-Location $root
try {
    $expected = @(git -c core.quotepath=false ls-files --cached --others --exclude-standard | Sort-Object -Unique)
    if ($LASTEXITCODE -ne 0) { throw 'Cannot enumerate project files using Git.' }
    foreach ($document in 'docs/file-index.md', 'README.md') {
        $content = Get-Content -Raw -Encoding UTF8 -LiteralPath $document
        $listed = @([regex]::Matches($content, '(?m)^\| `([^`]+)` \|') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
        $difference = Compare-Object $expected $listed
        if ($difference) {
            $difference | Format-Table | Out-Host
            throw "File inventory mismatch in $document."
        }
        Write-Output "$document OK ($($listed.Count) files)"
    }
} finally { Pop-Location }
