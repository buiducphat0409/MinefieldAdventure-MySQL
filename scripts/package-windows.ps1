param(
    [Parameter(Mandatory = $true)][string]$JdkArchive,
    [string]$Destination,
    [string]$BuildDirectory
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$version = ([xml](Get-Content -Raw -LiteralPath (Join-Path $root 'pom.xml'))).project.version
if ($version -notmatch '\A\d+\.\d+\.\d+\z') { throw 'Packaging requires a numeric project version.' }
$target = Join-Path $root 'target'
if (!$BuildDirectory) { $BuildDirectory = Join-Path $target "build-$version" }
$jar = Join-Path $BuildDirectory 'minefield-adventure.jar'
if (!(Test-Path -LiteralPath $jar)) { throw 'Build with scripts/build.ps1 first.' }
if (!$Destination) { $Destination = Join-Path $target "release-$version" }
if (Test-Path -LiteralPath $Destination) { throw 'Release destination already exists. Choose a new directory.' }
$bundle = Join-Path $Destination 'MinefieldAdventure'
$jdkVersion = '17.0.21.1+2'
$jdkSha256 = 'EAFBA0944F777ABDC74D5AAD16049C9B5A1275B6CE99E2939BA9F7F3E6F08C87'
$jdkZip = (Resolve-Path -LiteralPath $JdkArchive).Path
if ((Get-FileHash -LiteralPath $jdkZip -Algorithm SHA256).Hash -ne $jdkSha256) {
    throw "Expected the official Windows x64 Eclipse Temurin $jdkVersion ZIP (SHA-256 $jdkSha256)."
}
$libraries = @('error_prone_annotations-2.27.0.jar', 'flatlaf-3.5.4.jar', 'gson-2.11.0.jar',
    'mysql-connector-j-9.7.0.jar', 'protobuf-java-4.31.1.jar', 'slf4j-api-1.7.36.jar',
    'slf4j-simple-1.7.36.jar', 'sqlite-jdbc-3.46.1.0.jar')
$libPath = Join-Path $BuildDirectory 'lib'
if (Compare-Object $libraries @(Get-ChildItem -LiteralPath $libPath -Force | Select-Object -ExpandProperty Name)) {
    throw 'The build must contain exactly the eight reviewed runtime libraries.'
}
$licensesPath = Join-Path $root 'licenses'
foreach ($license in @('Apache-2.0.txt', 'SLF4J-LICENSE.txt', 'Protobuf-4.31.1-LICENSE.txt')) {
    if (!(Test-Path -LiteralPath (Join-Path $licensesPath $license) -PathType Leaf)) {
        throw "Missing distribution license: $license"
    }
}
if ((Get-FileHash -LiteralPath (Join-Path $licensesPath 'Protobuf-4.31.1-LICENSE.txt')).Hash -ne
        '6E5E117324AFD944DCF67F36CF329843BC1A92229A8CD9BB573D7A83130FEA7D') {
    throw 'The packaged Protobuf license differs from upstream v31.1.'
}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $jar).Path)
try {
    $reader = [IO.StreamReader]::new($archive.GetEntry('META-INF/MANIFEST.MF').Open())
    try {
        if ($reader.ReadToEnd() -notmatch ('(?m)^Implementation-Version: ' + [regex]::Escape($version) + '\r?$')) {
            throw 'JAR version differs from pom.xml.'
        }
    } finally { $reader.Dispose() }
} finally { $archive.Dispose() }
$stage = Join-Path $target ('jpackage-input-' + [guid]::NewGuid().ToString('N'))
$toolchain = Join-Path $target ('jpackage-jdk-' + [guid]::NewGuid().ToString('N'))
[IO.Compression.ZipFile]::ExtractToDirectory($jdkZip, $toolchain)
$jdk = Join-Path $toolchain "jdk-$jdkVersion"
$jpackage = Join-Path $jdk 'bin/jpackage.exe'
$jdkRelease = Get-Content -Raw -LiteralPath (Join-Path $jdk 'release')
foreach ($field in @('IMPLEMENTOR="Eclipse Adoptium"', "JAVA_RUNTIME_VERSION=`"$jdkVersion`"",
        'OS_ARCH="x86_64"', 'OS_NAME="Windows"')) {
    if ($jdkRelease -notmatch ('(?m)^' + [regex]::Escape($field) + '\r?$')) {
        throw "Pinned JDK metadata mismatch: $field"
    }
}
New-Item -ItemType Directory -Path $stage | Out-Null
Copy-Item -LiteralPath $jar -Destination $stage
Copy-Item -LiteralPath (Join-Path $BuildDirectory 'lib') -Destination $stage -Recurse
Copy-Item -LiteralPath (Join-Path $root 'THIRD_PARTY_NOTICES.md') -Destination $stage
Copy-Item -LiteralPath (Join-Path $root 'licenses') -Destination $stage -Recurse
$argsForPackage = @('--type','app-image','--name','MinefieldAdventure','--app-version',$version,
    '--input',$stage,'--dest',$Destination,'--main-jar','minefield-adventure.jar','--main-class','com.minefield.Main',
    '--add-modules','java.desktop,java.sql,java.naming,java.logging,jdk.crypto.ec,jdk.unsupported')
$icon = Join-Path $root 'src/main/resources/assets/branding/minefield.ico'
if (Test-Path -LiteralPath $icon -PathType Leaf) {
    $argsForPackage += @('--icon',$icon)
}
& $jpackage @argsForPackage
if ($LASTEXITCODE -ne 0) { throw "jpackage failed ($LASTEXITCODE)" }
$runtimeRelease = Get-Content -Raw -LiteralPath (Join-Path $bundle 'runtime/release')
if ($runtimeRelease -notmatch ('(?m)^JAVA_VERSION="' + [regex]::Escape(($jdkVersion -split '\+')[0]) + '"\r?$')) {
    throw 'The runtime in the app-image differs from the pinned JDK.'
}
if (!(Test-Path -LiteralPath (Join-Path $bundle 'runtime/legal/java.base/LICENSE') -PathType Leaf)) {
    throw 'The generated runtime is missing legal notices.'
}
Copy-Item -LiteralPath $jar -Destination $Destination
Copy-Item -LiteralPath (Join-Path $stage 'lib'),(Join-Path $stage 'THIRD_PARTY_NOTICES.md'),(Join-Path $stage 'licenses') -Destination $Destination -Recurse
Copy-Item -LiteralPath (Join-Path $root 'config/release-runtime.example.properties'),(Join-Path $root 'config/release-recovery.example.properties') -Destination $Destination
Write-Output $bundle
