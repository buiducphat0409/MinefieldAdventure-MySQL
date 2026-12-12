param(
    [Parameter(Mandatory = $true)][string]$FixtureSqlite,
    [Parameter(Mandatory = $true)][string]$JavaHome,
    [string]$Candidate = 'target/10b2.8-rc4',
    [string]$MySqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [string]$Maven = 'mvn.cmd',
    [string]$MavenRepository
)
$ErrorActionPreference = 'Stop'
$port = 33532
$seed = (Resolve-Path -LiteralPath $FixtureSqlite).Path
if ((Get-FileHash -LiteralPath $seed).Hash -ne '6A2DE54CD3AF9A3D03C5E74E125ABA35E2767CBC94DDDC4AC97C2E55F7C292C6') {
    throw 'Supply the reviewed 11A.5a synthetic SQLite snapshot.'
}
$jdk = (Resolve-Path -LiteralPath $JavaHome).Path
$package = (Resolve-Path -LiteralPath $Candidate).Path
$mysqlBinPath = (Resolve-Path -LiteralPath $MySqlBin).Path
$mvn = (Get-Command $Maven -CommandType Application).Source
if (Get-ChildItem Env: | Where-Object Name -Like 'DB_*') { throw 'Use a terminal without DB_* overrides.' }
if (netstat -an | Select-String -Quiet ":$port\s+.*LISTENING") { throw "Fixture port $port is occupied." }
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$cache = New-Item -ItemType Directory -Force (Join-Path $root '.cache')
$fixture = Join-Path $cache.FullName ('10b28-legacy-' + [guid]::NewGuid())
& (Join-Path $PSScriptRoot 'protect-mysql-archive-directory.ps1') -Directory $fixture
$data = Join-Path $fixture 'data'
$rootCnf = Join-Path $fixture 'root.cnf'
$init = Join-Path $fixture 'init.sql'
$log = Join-Path $fixture 'mysqld.log'
$server = Join-Path $mysqlBinPath 'mysqld.exe'
$mysql = Join-Path $mysqlBinPath 'mysql.exe'
$mysqlAdmin = Join-Path $mysqlBinPath 'mysqladmin.exe'
$java = Join-Path $jdk 'bin/java.exe'
$secret = @{}
foreach ($account in 'root', 'minefield_dev', 'minefield_app', 'minefield_recover') {
    $secret[$account] = [guid]::NewGuid().ToString('N')
}
@"
[client]
user=root
password=$($secret['root'])
host=127.0.0.1
port=$port
protocol=TCP
ssl-mode=REQUIRED
"@ | Set-Content -LiteralPath $rootCnf -Encoding ASCII
$bootstrap = @'
ALTER USER 'root'@'localhost' IDENTIFIED BY '{0}';
CREATE USER 'minefield_dev'@'127.0.0.1' IDENTIFIED BY '{1}' REQUIRE SSL;
CREATE USER 'minefield_app'@'127.0.0.1' IDENTIFIED BY '{2}' REQUIRE SSL;
CREATE USER 'minefield_recover'@'127.0.0.1' IDENTIFIED BY '{3}' REQUIRE SSL;
CREATE DATABASE minefield_adventure_stage_fixture CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
GRANT SELECT, INSERT, UPDATE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER
    ON `minefield\_adventure\_stage\_fixture`.* TO 'minefield_dev'@'127.0.0.1';
'@
($bootstrap -f $secret['root'], $secret['minefield_dev'], $secret['minefield_app'], $secret['minefield_recover']) |
    Set-Content -LiteralPath $init -Encoding ASCII

function Write-Profile($File, $Account, $Initial, $Alternate) {
    @"
DB_HOST=127.0.0.1
DB_PORT=$port
DB_NAME=$Initial
DB_TEST_NAME=$Alternate
DB_USER=$Account
DB_PASSWORD=$($secret[$Account])
DB_SSL_MODE=REQUIRED
"@ | Set-Content -LiteralPath (Join-Path $fixture $File) -Encoding ASCII
}
Write-Profile 'migration.properties' 'minefield_dev' 'minefield_adventure' 'minefield_adventure_test'
Write-Profile 'runtime.properties' 'minefield_app' 'minefield_adventure_restore_lp_test' 'minefield_adventure_restore_lp_candidate'
Write-Profile 'recovery.properties' 'minefield_recover' 'minefield_adventure_restore_lp_test' 'minefield_adventure_restore_lp_candidate'

function Run-Checked($Program, [string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Fixture command failed ($LASTEXITCODE). See $fixture." }
}
$client = @("--defaults-file=$rootCnf", '--host=127.0.0.1', "--port=$port", '--protocol=TCP')
function Query-Fixture([string]$Statement) {
    Run-Checked $mysql ($client + @('--batch', '--raw', '--skip-column-names', '--skip-reconnect', '-e', $Statement))
}
function Initialize-Catalog($Selector) {
    Run-Checked $java ($foundation + @('stage-migrate', $Selector))
}

$env:JAVA_HOME = $jdk
$env:Path = "$jdk\bin;$env:Path"
$tmp = (New-Item -ItemType Directory (Join-Path $fixture 'tmp')).FullName
$env:TEMP = $tmp
$env:TMP = $tmp
Push-Location $root
try {
    Run-Checked $server @('--no-defaults', '--initialize-insecure', "--datadir=$data", ("--log-error=" + (Join-Path $fixture 'initialize.log')))
    $process = Start-Process -FilePath $server -ArgumentList @('--no-defaults',
        ('--datadir="{0}"' -f $data), "--port=$port", '--bind-address=127.0.0.1', '--mysqlx=OFF',
        '--skip-log-bin', ('--init-file="{0}"' -f $init), ('--log-error="{0}"' -f $log)) -WindowStyle Hidden -PassThru
    Write-Output "LEGACY_FIXTURE_PATH $fixture"
    for ($i = 0; $i -lt 120; $i++) {
        if ($process.HasExited) { throw "Fixture server exited. See $log." }
        if ((Test-Path -LiteralPath $log) -and (Select-String -LiteralPath $log -Pattern "ready for connections.*port: $port" -Quiet)) { break }
        Start-Sleep -Milliseconds 250
    }
    $identity = (Query-Fixture 'SELECT @@port, @@datadir') -split "`t", 2
    if ($identity.Count -ne 2 -or $identity[0] -ne "$port" -or
        [IO.Path]::GetFullPath($identity[1]).TrimEnd('\', '/') -ne $data) {
        throw 'The listener does not use this fixture data directory.'
    }
    try {
        Query-Fixture 'source scripts/provision-11a5b-restore-test.sql' | Out-Null
        Query-Fixture 'source scripts/provision-11a5c-deployment-accounts.sql' | Out-Null
        $operatorProfile = Join-Path $fixture 'migration.properties'
        $foundation = @("-Dminefield.mysql.config=$operatorProfile", '-cp',
            "$package/minefield-adventure.jar;$package/lib/*", 'com.minefield.database.MySqlFoundation')
        foreach ($catalog in 'fixture', 'minefield_adventure_restore_test', 'minefield_adventure_restore_candidate',
            'minefield_adventure_restore_lp_test', 'minefield_adventure_restore_lp_candidate') {
            Initialize-Catalog $catalog
        }
        Query-Fixture 'source scripts/install-11a5c-deployment-grants.sql' | Out-Null
        Query-Fixture 'source scripts/install-11a5c-readiness-metadata.sql' | Out-Null
        $dry = @(Run-Checked $java ($foundation + @('data-dry-run', 'fixture', $seed)))
        if ($dry[0] -notmatch '^READY_TO_IMPORT target=minefield_adventure_stage_fixture source-sha256=([a-f0-9]{64}) target-digest-before=[a-f0-9]{64} plan=([a-f0-9]{64})$') {
            throw 'Expected a pristine fixture and a valid SQLite migration plan.'
        }
        $sourceHash = $Matches[1]
        $token = $Matches[2]
        $import = @(Run-Checked $java ($foundation + @('data-import', 'fixture', $seed, $sourceHash, $token)))
        $import[0]
        $mavenArgs = @('-B', "-Dminefield.build.directory=$fixture/build",
            "-DargLine=-Djava.io.tmpdir=`"$tmp`" -Dorg.sqlite.tmpdir=`"$tmp`"", "-Dminefield.mysql.config=$operatorProfile",
            "-Dminefield.mysql.runtime.config=$fixture/runtime.properties", "-Dminefield.mysql.recovery.config=$fixture/recovery.properties",
            '-Dminefield.recovery.it=true', '-Dminefield.deployment.it=true', "-Dminefield.deployment.fixture.port=$port",
            "-Dminefield.deployment.fixture=$seed",
            '-Dtest=MySqlBackupArchiveIT#restoresAndSwitchesRouteWithCrashProtectionAndRevokesSessions,MySqlDeploymentAccountsIT', 'test')
        if ($MavenRepository) { $mavenArgs = @('-o', "-Dmaven.repo.local=$MavenRepository") + $mavenArgs }
        Run-Checked $mvn $mavenArgs
        Write-Output "MYSQL_LEGACY_FIXTURE_OK $fixture"
    } finally {
        Run-Checked $mysqlAdmin ($client + @('shutdown'))
    }
} finally {
    Pop-Location
}
