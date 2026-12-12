param(
    [Parameter(Mandatory = $true)][string]$Fixture,
    [string]$MySqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [string]$Candidate = 'target/10b2.3-candidate',
    [string]$JavaHome = 'target/release-0.8.0-bootstrap/MinefieldAdventure/runtime'
)
$ErrorActionPreference = 'Stop'
$workspace = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
Set-Location -LiteralPath $workspace
$homePath = (Resolve-Path -LiteralPath $Fixture).Path
$cache = (Resolve-Path -LiteralPath '.cache').Path
if ((Split-Path -Parent $homePath) -ne $cache -or (Split-Path -Leaf $homePath) -notmatch '^10b22-release-[a-f0-9-]{36}$') {
    throw 'Supply the fixture created by start-mysql-release-fixture.ps1.'
}
$mysql = (Resolve-Path -LiteralPath (Join-Path $MySqlBin 'mysql.exe')).Path
$java = (Resolve-Path -LiteralPath (Join-Path $JavaHome 'bin/java.exe')).Path
$jar = (Resolve-Path -LiteralPath (Join-Path $Candidate 'minefield-adventure.jar')).Path
$client = @("--defaults-file=$(Join-Path $homePath 'root.cnf')", '--host=127.0.0.1', '--port=33531',
    '--protocol=TCP', '--skip-reconnect', '--batch', '--raw', '--skip-column-names')

function Invoke-FixtureSql([string]$Command) {
    & $mysql @client -e $Command
    if ($LASTEXITCODE -ne 0) { throw "Fixture SQL failed with $LASTEXITCODE." }
}

function Assert-Launcher([string]$Directory, [string]$Expected, [int]$ExitCode) {
    $ErrorActionPreference = 'Continue'
    $output = & $java "-Dminefield.mysql.release.home=$Directory" -jar $jar --mysql-release-check 2>&1
    if ($LASTEXITCODE -ne $ExitCode -or ($output | Out-String) -notmatch [regex]::Escape($Expected)) {
        throw "Unexpected launcher result, expected $Expected with exit $ExitCode. Output: $output"
    }
}

$identity = (Invoke-FixtureSql 'SELECT @@port, @@datadir') -split "`t", 2
$fixtureData = (Resolve-Path -LiteralPath (Join-Path $homePath 'data')).Path
if ($identity.Count -ne 2 -or $identity[0] -ne '33531' -or
        [IO.Path]::GetFullPath($identity[1]).TrimEnd('\', '/') -ne $fixtureData) {
    throw 'The MySQL listener does not use this fixture data directory.'
}
Assert-Launcher $homePath 'MySQL release V001 READY minefield_adventure' 0
Assert-Launcher (Join-Path $homePath 'untrusted') 'db.mysqlConnection' 1

$runtimeGrant = "SELECT ON minefield_adventure.user_missions"
Invoke-FixtureSql "REVOKE $runtimeGrant FROM 'minefield_release_app'@'127.0.0.1'"
try {
    Assert-Launcher $homePath 'db.mysqlSchema' 1
    Write-Output 'MYSQL_RELEASE_LAUNCHER_REJECTED_MISSING_RUNTIME_GRANT'
} finally {
    Invoke-FixtureSql "GRANT $runtimeGrant TO 'minefield_release_app'@'127.0.0.1'"
}
Assert-Launcher $homePath 'MySQL release V001 READY minefield_adventure' 0

Invoke-FixtureSql 'CREATE TABLE IF NOT EXISTS minefield_adventure_deploy.fixture_grant_probe (id INT PRIMARY KEY)'
$probeGrant = 'SELECT ON minefield_adventure_deploy.fixture_grant_probe'
Invoke-FixtureSql "GRANT $probeGrant TO 'minefield_release_recover'@'127.0.0.1'"
try {
    Assert-Launcher $homePath 'db.mysqlSchema' 1
    Write-Output 'MYSQL_RELEASE_LAUNCHER_REJECTED_EXCESS_RECOVERY_GRANT'
} finally {
    Invoke-FixtureSql "REVOKE $probeGrant FROM 'minefield_release_recover'@'127.0.0.1'"
}
Assert-Launcher $homePath 'MySQL release V001 READY minefield_adventure' 0
Write-Output 'MYSQL_RELEASE_LAUNCHER_GRANTS_AND_TLS_OK'
