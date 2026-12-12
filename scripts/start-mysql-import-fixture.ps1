param(
    [string]$MySqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
)
$ErrorActionPreference = 'Stop'
$port = 33318
if (netstat -an | Select-String -Quiet ":$port\s+.*LISTENING") {
    throw "The isolated import fixture port $port is already listening."
}
$server = (Resolve-Path -LiteralPath (Join-Path $MySqlBin 'mysqld.exe')).Path
$workspace = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$cache = (New-Item -ItemType Directory -Path (Join-Path $workspace '.cache') -Force).FullName
$fixture = (New-Item -ItemType Directory -Path (Join-Path $cache ('10b23-import-' + [guid]::NewGuid()))).FullName
$data = Join-Path $fixture 'data'
$initLog = Join-Path $fixture 'initialize.log'
$log = Join-Path $fixture 'mysqld.log'

# Initialize a new data directory. MySQL generates an isolated root password in the log.
& $server --no-defaults --initialize "--datadir=$data" "--log-error=$initLog"
if ($LASTEXITCODE -ne 0) { throw "MySQL initialization failed. Inspect the isolated log at $initLog." }

$password = [guid]::NewGuid().ToString('N')
$init = Join-Path $fixture 'init.sql'
$sql = @'
CREATE DATABASE minefield_adventure_stage_fixture CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin;
CREATE USER 'minefield_dev'@'127.0.0.1' IDENTIFIED BY '{0}' REQUIRE SSL;
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, REFERENCES, CREATE VIEW, SHOW VIEW, TRIGGER ON `minefield\_adventure\_stage\_fixture`.* TO 'minefield_dev'@'127.0.0.1';
'@
($sql -f $password) | Set-Content -LiteralPath $init -Encoding ASCII

$profile = Join-Path $fixture 'migration.properties'
@"
DB_HOST=127.0.0.1
DB_PORT=$port
DB_NAME=minefield_adventure
DB_TEST_NAME=minefield_adventure_test
DB_USER=minefield_dev
DB_PASSWORD=$password
DB_SSL_MODE=REQUIRED
"@ | Set-Content -LiteralPath $profile -Encoding ASCII

$process = Start-Process -FilePath $server -ArgumentList @(
    '--no-defaults', ('--datadir="{0}"' -f $data), "--port=$port",
    '--bind-address=127.0.0.1', '--mysqlx=OFF', '--skip-log-bin',
    ('--init-file="{0}"' -f $init), ('--log-error="{0}"' -f $log)
) -WorkingDirectory $fixture -WindowStyle Hidden -PassThru
for ($attempt = 0; $attempt -lt 120; $attempt++) {
    if ($process.HasExited) { throw "Isolated MySQL stopped. Inspect $log." }
    if (Test-Path -LiteralPath $log) {
        if (Select-String -LiteralPath $log -Pattern "ready for connections.*port: $port" -Quiet) {
            if (Select-String -LiteralPath $log -Pattern '\[ERROR\]' -Quiet) {
                Stop-Process -Id $process.Id
                throw "Isolated MySQL startup reported an error. Inspect $log without printing credentials."
            }
            Write-Output "MYSQL_IMPORT_FIXTURE_READY port=$port pid=$($process.Id)"
            Write-Output "profile=$profile"
            exit 0
        }
    }
    Start-Sleep -Milliseconds 250
}
throw "Isolated MySQL did not become ready. PID $($process.Id), log $log."
