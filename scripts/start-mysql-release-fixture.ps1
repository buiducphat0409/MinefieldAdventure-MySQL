param(
    [string]$MySqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [string]$OpenSsl = 'C:\Program Files\Git\usr\bin\openssl.exe',
    [string]$Candidate = 'target/10b2.3-candidate',
    [string]$JavaHome = 'target/release-0.8.0-bootstrap/MinefieldAdventure/runtime'
)
$ErrorActionPreference = 'Stop'
$port = 33531
$workspace = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
Set-Location -LiteralPath $workspace
if (netstat -an | Select-String -Quiet ":$port\s+.*LISTENING") {
    throw "Port $port is already in use. Keep that instance and free the port before creating a new fixture."
}
$server = (Resolve-Path -LiteralPath (Join-Path $MySqlBin 'mysqld.exe')).Path
$mysql = (Resolve-Path -LiteralPath (Join-Path $MySqlBin 'mysql.exe')).Path
$opensslExe = (Resolve-Path -LiteralPath $OpenSsl).Path
$jdk = (Resolve-Path -LiteralPath $JavaHome).Path
$java = Join-Path $jdk 'bin/java.exe'
$keytool = Join-Path $jdk 'bin/keytool.exe'
$build = (Resolve-Path -LiteralPath $Candidate).Path
$jar = (Resolve-Path -LiteralPath (Join-Path $build 'minefield-adventure.jar')).Path
$cache = (New-Item -ItemType Directory -Path (Join-Path $workspace '.cache') -Force).FullName
$fixture = Join-Path $cache ('10b22-release-' + [guid]::NewGuid())
& (Join-Path $PSScriptRoot 'protect-mysql-archive-directory.ps1') -Directory $fixture
$data = Join-Path $fixture 'data'
$init = Join-Path $fixture 'init.sql'
$log = Join-Path $fixture 'mysqld.log'
$rootProfile = Join-Path $fixture 'root.cnf'
$operatorProfile = Join-Path $fixture 'operator.properties'
$untrusted = (New-Item -ItemType Directory -Path (Join-Path $fixture 'untrusted')).FullName

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "Fixture tool exited with $LASTEXITCODE. Inspect $fixture." }
}

function Invoke-FixtureSql([string]$Command) {
    Invoke-Checked $mysql @("--defaults-file=$rootProfile", '--batch', '--skip-column-names', '--skip-reconnect', '-e', $Command)
}

function Write-ReleaseProfiles([string]$Directory, [string]$TrustStore) {
    $trustUrl = ([Uri]::new($TrustStore)).AbsoluteUri
    $common = @"
DB_HOST=127.0.0.1
DB_PORT=$port
DB_NAME=minefield_adventure
DB_RECOVERY_NAME=minefield_adventure_restore_release_candidate
DB_SSL_MODE=VERIFY_IDENTITY
DB_TRUSTSTORE_URL=$trustUrl
DB_TRUSTSTORE_PASSWORD=$trustPassword
"@
    "$common`r`nDB_USER=minefield_release_app`r`nDB_PASSWORD=$runtimePassword" |
        Set-Content -LiteralPath (Join-Path $Directory 'runtime.local.properties') -Encoding ASCII
    "$common`r`nDB_USER=minefield_release_recover`r`nDB_PASSWORD=$recoveryPassword" |
        Set-Content -LiteralPath (Join-Path $Directory 'recovery.local.properties') -Encoding ASCII
}

Push-Location -LiteralPath $fixture
try {
    'subjectAltName=IP:127.0.0.1', 'extendedKeyUsage=serverAuth' | Set-Content -LiteralPath 'server.ext' -Encoding ASCII
    Invoke-Checked $opensslExe @('req','-x509','-newkey','rsa:2048','-nodes','-sha256','-days','3',
        '-subj','/CN=Minefield Fixture CA','-keyout','ca-key.pem','-out','ca.pem') 2> 'openssl-ca.log'
    Invoke-Checked $opensslExe @('req','-newkey','rsa:2048','-nodes','-sha256','-subj','/CN=Minefield Fixture',
        '-keyout','server-key.pem','-out','server.csr') 2> 'openssl-server.log'
    Invoke-Checked $opensslExe @('x509','-req','-in','server.csr','-CA','ca.pem','-CAkey','ca-key.pem',
        '-CAcreateserial','-days','3','-sha256','-extfile','server.ext','-out','server.pem') 2> 'openssl-sign.log'
    Invoke-Checked $opensslExe @('req','-x509','-newkey','rsa:2048','-nodes','-sha256','-days','3',
        '-subj','/CN=Untrusted Fixture CA','-keyout','untrusted-key.pem','-out','untrusted.pem') 2> 'openssl-untrusted.log'
    $env:MINEFIELD_FIXTURE_TRUST_PASSWORD = [guid]::NewGuid().ToString('N')
    $trustPassword = $env:MINEFIELD_FIXTURE_TRUST_PASSWORD
    try {
        foreach ($certificate in @('ca', 'untrusted')) {
            Invoke-Checked $keytool @('-importcert','-noprompt','-alias',$certificate,'-file',"$certificate.pem",'-storetype','PKCS12',
                '-keystore',"$certificate.p12",'-storepass:env','MINEFIELD_FIXTURE_TRUST_PASSWORD')
        }
    } finally {
        Remove-Item Env:MINEFIELD_FIXTURE_TRUST_PASSWORD
    }
} finally {
    Pop-Location
}

$rootPassword = [guid]::NewGuid().ToString('N')
$operatorPassword = [guid]::NewGuid().ToString('N')
$runtimePassword = [guid]::NewGuid().ToString('N')
$recoveryPassword = [guid]::NewGuid().ToString('N')
$startupSql = @'
ALTER USER 'root'@'localhost' IDENTIFIED BY '{0}';
CREATE DATABASE minefield_adventure CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
CREATE USER 'minefield_dev'@'127.0.0.1' IDENTIFIED BY '{1}' REQUIRE SSL;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER ON `minefield\_adventure`.* TO 'minefield_dev'@'127.0.0.1';
CREATE USER 'minefield_release_app'@'127.0.0.1' IDENTIFIED BY '{2}' REQUIRE SSL;
CREATE USER 'minefield_release_recover'@'127.0.0.1' IDENTIFIED BY '{3}' REQUIRE SSL;
'@
($startupSql -f $rootPassword, $operatorPassword, $runtimePassword, $recoveryPassword) |
    Set-Content -LiteralPath $init -Encoding ASCII
@"
[client]
host=127.0.0.1
port=$port
protocol=TCP
ssl-mode=REQUIRED
user=root
password=$rootPassword
"@ | Set-Content -LiteralPath $rootProfile -Encoding ASCII
@"
DB_HOST=127.0.0.1
DB_PORT=$port
DB_NAME=minefield_adventure
DB_TEST_NAME=minefield_adventure_test
DB_USER=minefield_dev
DB_PASSWORD=$operatorPassword
DB_SSL_MODE=REQUIRED
"@ | Set-Content -LiteralPath $operatorProfile -Encoding ASCII
Write-ReleaseProfiles $fixture (Join-Path $fixture 'ca.p12')
Write-ReleaseProfiles $untrusted (Join-Path $fixture 'untrusted.p12')

$overrides = @(Get-ChildItem Env: | Where-Object Name -like 'DB_*')
if ($overrides.Count -gt 0) { throw 'Clear DB_* overrides before invoking the Foundation runner for this fixture.' }
Invoke-Checked $server @('--no-defaults','--initialize-insecure',"--datadir=$data",("--log-error=" + (Join-Path $fixture 'initialize.log')))
$process = Start-Process -FilePath $server -ArgumentList @(
    '--no-defaults', ('--datadir="{0}"' -f $data), "--port=$port", '--bind-address=127.0.0.1',
    '--mysqlx=OFF', '--skip-log-bin', ('--init-file="{0}"' -f $init), ('--log-error="{0}"' -f $log),
    ('--ssl-ca="{0}\ca.pem"' -f $fixture), ('--ssl-cert="{0}\server.pem"' -f $fixture),
    ('--ssl-key="{0}\server-key.pem"' -f $fixture)
) -WorkingDirectory $fixture -WindowStyle Hidden -PassThru
Write-Output "fixture=$fixture monitor=$($process.Id)"
for ($attempt = 0; $attempt -lt 120; $attempt++) {
    if ($process.HasExited) { throw "Isolated server stopped. Inspect $log." }
    if ((Test-Path -LiteralPath $log) -and (Select-String -LiteralPath $log -Pattern "ready for connections.*port: $port" -Quiet)) { break }
    Start-Sleep -Milliseconds 250
}
if ((Invoke-FixtureSql 'SELECT @@port') -ne "$port") { throw 'Unexpected MySQL fixture port' }
if (Select-String -LiteralPath $log -Pattern '\[ERROR\]' -Quiet) { throw 'Inspect the isolated MySQL startup log before proceeding.' }

Invoke-FixtureSql "source scripts/provision-11a6-release-accounts.sql"
$foundation = @("-Dminefield.mysql.config=$operatorProfile", '-cp', "$jar;$build/lib/*", 'com.minefield.database.MySqlFoundation')
Invoke-Checked $java ($foundation + @('migrate', 'main'))
Invoke-Checked $java ($foundation + @('stage-migrate', 'minefield_adventure_restore_release_candidate'))
Invoke-FixtureSql "source scripts/install-11a6-release-grants.sql" | Out-Null
Invoke-FixtureSql "source scripts/install-11a6-admin-bootstrap.sql" | Out-Null
Write-Output "MYSQL_RELEASE_FIXTURE_READY port=$port profile=$fixture"
