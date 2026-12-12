$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version = ([xml](Get-Content -Raw -LiteralPath (Join-Path $root 'pom.xml'))).project.version
if ($version -notmatch '\A\d+\.\d+\.\d+\z') { throw 'Expected a numeric project version.' }
$jar = Join-Path $root "target/build-$version/minefield-adventure.jar"
if (!(Test-Path -LiteralPath $jar)) { throw 'Run scripts/build.ps1 first.' }
& java -jar $jar @args
exit $LASTEXITCODE
