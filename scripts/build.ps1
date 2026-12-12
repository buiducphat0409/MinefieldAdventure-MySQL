$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version = ([xml](Get-Content -Raw -LiteralPath (Join-Path $root 'pom.xml'))).project.version
if ($version -notmatch '\A\d+\.\d+\.\d+\z') { throw 'Expected a numeric project version.' }
$build = Join-Path $root "target/build-$version"
Push-Location $root
try {
    & mvn.cmd "-Dminefield.build.directory=$build" clean package
    if ($LASTEXITCODE -ne 0) { throw "Maven failed ($LASTEXITCODE)" }
} finally { Pop-Location }
