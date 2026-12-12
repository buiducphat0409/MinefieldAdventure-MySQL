# Nghiệm thu RC4 trên máy Windows thứ hai

Mục tiêu là lấy bằng chứng để đóng **D-02**. Dùng RC4 có sẵn, giữ nguyên cả thư mục ứng viên. Trên máy thành viên đang dùng hằng ngày, tạo VM Windows 11 x64 mới nếu máy đó đã có cấu hình Minefield. Một tài khoản Windows mới hoặc một thư mục khác trên máy cũ chỉ giúp tách cấu hình. Khi dùng VM, bật thiết bị âm thanh ảo, đăng nhập desktop tương tác và phát âm kiểm tra của Windows trước khi thử game. [ISO Windows 11](https://www.microsoft.com/software-download/windows11)

## 1. Nhận bộ kiểm thử

Chỉ cần gửi **`10b2.8-rc4-windows-test.zip`** trong `target/10b2.8-rc4-windows-test/` và SHA-256 của ZIP qua cùng kênh bàn giao. Giải nén vào thư mục mới cục bộ dễ truy cập, ví dụ `C:\Minefield-RC4`. Gốc thư mục sau giải nén có:

| Đường dẫn | Dùng để |
|---|---|
| `rc4/` | Chạy JAR với `lib/` cạnh JAR hoặc chạy nguyên app-image `MinefieldAdventure/`. Giữ cả giấy phép, notices và runtime. |
| `rc4-sha256.txt` | Đối chiếu SHA-256 toàn bộ 185 file RC4. |
| `tools/temurin.zip` | JDK Temurin 17.0.21.1+2 x64 chính thức, dùng để chạy JAR, bootstrap và keytool. EXE có runtime riêng. |
| `scripts/` | Sáu script PowerShell/SQL hiện có để dựng fixture, kiểm TLS/grant và cấp ACL. |
| `docs/windows-clean-test-guide.md` | Trình tự thử và mẫu kết quả ở cuối tài liệu. |

Không cần Eclipse, Maven, kho mã nguồn, bản 0.8.0 hoặc chép profile từ máy cũ. Khi gửi lại bằng chứng, chỉ gửi thư mục `evidence/` đã rà và checklist đã điền. Giữ `.cache/`, mật khẩu, chứng chỉ riêng, datadir và archive MySQL trên máy thử.

## 2. Chuẩn bị MySQL và kiểm SHA-256

1. Tải **MySQL Community Server 8.0.46 Windows x64 ZIP** từ Oracle và giải nén, ví dụ tới `C:\Tools\mysql-8.0.46-winx64`. Chỉ dùng các binary trong `bin\`. Script tự tạo instance và datadir, không cần đăng ký Windows Service hoặc cấu hình lại instance sẵn có. Nếu Windows báo thiếu DLL Visual C++ khi chạy `mysqld.exe --version`, cài Visual C++ Redistributable x64 theo hướng dẫn Oracle. [MySQL 8.0](https://dev.mysql.com/downloads/mysql/8.0.html) · [Hướng dẫn MySQL trên Windows](https://dev.mysql.com/doc/refman/8.0/en/windows-installation.html)
2. Cài Git for Windows để lấy OpenSSL hoặc chỉ định `openssl.exe` đã có. Đường dẫn mặc định thường là `C:\Program Files\Git\usr\bin\openssl.exe`. [Git for Windows](https://git-scm.com/install/windows)
3. Mở **Windows PowerShell 5.1** bằng tài khoản Windows thường dùng để chạy game. Dùng cùng một terminal cho các bước. Từ thư mục giải nén, kiểm checksum, rồi giải nén JDK mà không thêm vào PATH. JDBC Connector/J 9.7.0 đã có ở `rc4/lib/` và `rc4/MinefieldAdventure/app/lib/`, launcher tự dùng classpath trong gói.

```powershell
Set-Location -LiteralPath 'C:\Minefield-RC4'
$base = (Get-Location).Path
$candidate = (Resolve-Path '.\rc4').Path
$manifest = (Resolve-Path '.\rc4-sha256.txt').Path
if ((Get-FileHash $manifest).Hash -ne '1ca4c21fff9e3b404b5aad3dfbe659f9210e1269e218b82af76a3de1f00ecbbd') {
    throw 'RC4 manifest mismatch'
}
$rows = @(Get-Content -LiteralPath $manifest)
if ($rows.Count -ne 185 -or @(Get-ChildItem $candidate -Recurse -File -Force).Count -ne 185) { throw 'RC4 file count mismatch' }
foreach ($row in $rows) {
    $file, $hash = $row -split ' ', 2
    if ((Get-FileHash -LiteralPath (Join-Path $candidate $file)).Hash -ne $hash) { throw "RC4 hash mismatch $file" }
}
$zip = (Resolve-Path '.\tools\temurin.zip').Path
$jdkHash = (Get-FileHash $zip).Hash
if ($jdkHash -ne 'eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87') { throw 'Temurin ZIP mismatch' }
Expand-Archive -LiteralPath $zip -DestinationPath '.\tools'
$jdk = (Resolve-Path '.\tools\jdk-17.0.21.1+2').Path
$java = Join-Path $jdk 'bin\java.exe'
$mysqlBin = (Resolve-Path (Read-Host 'Duong dan thu muc bin cua MySQL 8.0')).Path
$openssl = (Resolve-Path (Read-Host 'Duong dan day du den openssl.exe')).Path
$evidence = (New-Item -ItemType Directory -Force '.\evidence').FullName
Get-CimInstance Win32_OperatingSystem | Select-Object Caption,Version,BuildNumber,OSArchitecture |
    Out-File "$evidence\environment.txt" -Encoding utf8
& $java -version 2>&1 | Out-File "$evidence\environment.txt" -Append -Encoding utf8
& "$mysqlBin\mysqld.exe" --version | Out-File "$evidence\environment.txt" -Append -Encoding utf8
& $openssl version | Out-File "$evidence\environment.txt" -Append -Encoding utf8
Get-Content "$candidate\MinefieldAdventure\runtime\release" | Select-String '^JAVA_VERSION=|^MODULES=' |
    Out-File "$evidence\environment.txt" -Append -Encoding utf8
@("RC4 SHA-256 matched 185 files", "Temurin ZIP SHA-256 $jdkHash") |
    Set-Content "$evidence\integrity.txt" -Encoding utf8
```

Kiểm hash ZIP trước khi giải nén bằng `Get-FileHash -Algorithm SHA256 -LiteralPath <đường-dẫn-ZIP>` và đối chiếu giá trị người gửi cung cấp. [Bản Temurin chính thức](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.21.1%2B2)

## 3. Dựng MySQL cô lập và tạo Admin thử

Script chỉ mở loopback **127.0.0.1:33531**, dựng hai catalog V001 mới, sinh CA có SAN loopback và tạo danh tính SQL runtime/recovery tương đương release. Nếu cổng đã có listener hoặc có biến môi trường `DB_*`, xử lý trong môi trường thử riêng rồi chạy lại. Không dừng dịch vụ của người khác. Không cần Workbench. Nếu mở Workbench để xem, chọn đúng host/cổng fixture, dùng profile của fixture và TLS Verify Identity với CA `ca.pem`.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-mysql-release-fixture.ps1 -Candidate $candidate -JavaHome $jdk -MySqlBin $mysqlBin -OpenSsl $openssl
if ($LASTEXITCODE -ne 0) { throw 'Fixture setup failed' }
$fixture = (Resolve-Path (Read-Host 'Dan duong dan sau profile= o dong MYSQL_RELEASE_FIXTURE_READY')).Path
New-Item -ItemType Directory -Force "$fixture\route" | Out-Null
$archives = Join-Path $fixture 'route\mysql-recovery-protection'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\protect-mysql-archive-directory.ps1 -Directory $archives
if ($LASTEXITCODE -ne 0) { throw 'ACL setup failed' }
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-mysql-release-grants.ps1 -Fixture $fixture -Candidate $candidate -JavaHome $jdk -MySqlBin $mysqlBin |
    Tee-Object -FilePath "$evidence\grants.txt"
if ($LASTEXITCODE -ne 0) { throw 'Grant/TLS verification failed' }
& $java -cp "$candidate/minefield-adventure.jar;$candidate/lib/*" com.minefield.database.AdminBootstrap 33531
if ($LASTEXITCODE -ne 0) { throw 'Admin bootstrap failed' }
$archives
```

Kết quả mong đợi gồm `MYSQL_ARCHIVE_ACL_OK`, `MYSQL_RELEASE_LAUNCHER_GRANTS_AND_TLS_OK` và `ADMIN_BOOTSTRAP_OK minefield_adventure`. Ở bootstrap, nhập mật khẩu SQL của `minefield_dev` từ **`operator.properties` của fixture vừa tạo** qua dòng nhắc ẩn. Tạo tên và mật khẩu Admin dành riêng cho test. Trong GUI, dùng **Đăng ký người chơi** để tạo PLAYER. Guest không cần tài khoản. Ghi trạng thái bootstrap và ACL vào checklist, không ghi mật khẩu.

## 4. Chạy từng launcher và kiểm chức năng

Chạy khối sau hai lần, lần lượt nhập `JAR` và `EXE`. Trong mỗi cửa sổ, thực hiện bảng ở dưới và bước 5 rồi đóng bằng nút X. Lần thứ hai dùng cùng tài khoản PLAYER để kiểm dữ liệu và âm lượng sau mở lại. Chỉ thử Restore một lần, sau cùng. Có thể chạy lại launcher để làm phần Restore hoặc kiểm đăng nhập sau cutover.

```powershell
$mode = (Read-Host 'Nhap JAR hoac EXE').Trim().ToUpperInvariant()
$cwd = (New-Item -ItemType Directory -Path (Join-Path $env:TEMP ('Minefield-RC4-' + [guid]::NewGuid()))).FullName
Push-Location -LiteralPath $cwd
try {
    if ($mode -eq 'JAR') {
        & $java "-Dminefield.mysql.release.home=$fixture" -jar "$candidate\minefield-adventure.jar" --mysql-release-check |
            Tee-Object -FilePath "$evidence\jar-ready.txt"
        if ($LASTEXITCODE -ne 0) { throw 'JAR READY failed' }
        & $java "-Dminefield.mysql.release.home=$fixture" -jar "$candidate\minefield-adventure.jar" 2> "$evidence\jar-stderr.local.txt"
        "JAR close exit=$LASTEXITCODE" | Add-Content "$evidence\launch-results.txt"
    } elseif ($mode -eq 'EXE') {
        $savedOptions = $env:JAVA_TOOL_OPTIONS
        try {
            $env:JAVA_TOOL_OPTIONS = '-Dminefield.mysql.release.home="' + $fixture + '"'
            $exe = Join-Path $candidate 'MinefieldAdventure\MinefieldAdventure.exe'
            $check = Start-Process -FilePath $exe -WorkingDirectory $cwd -ArgumentList '--mysql-release-check' -Wait -PassThru
            "EXE READY exit=$($check.ExitCode)" | Add-Content "$evidence\launch-results.txt"
            if ($check.ExitCode -ne 0) { throw 'EXE READY failed' }
            $app = Start-Process -FilePath $exe -WorkingDirectory $cwd -Wait -PassThru
            "EXE close exit=$($app.ExitCode)" | Add-Content "$evidence\launch-results.txt"
            $env:JAVA_TOOL_OPTIONS = '-Dminefield.mysql.release.home="' + (Join-Path $fixture 'untrusted') + '"'
            $check = Start-Process -FilePath $exe -WorkingDirectory $cwd -ArgumentList '--mysql-release-check' -Wait -PassThru
            "EXE untrusted CA exit=$($check.ExitCode)" | Add-Content "$evidence\launch-results.txt"
            if ($check.ExitCode -ne 1) { throw 'EXE did not reject untrusted CA' }
        } finally {
            $env:JAVA_TOOL_OPTIONS = $savedOptions
        }
    } else { throw 'Select JAR or EXE' }
    $dbFiles = @(Get-ChildItem -LiteralPath $cwd -Recurse -File | Where-Object Extension -In '.db','.sqlite','.sqlite3')
    "$mode files SQLite in cwd=$($dbFiles.Count)" | Add-Content "$evidence\launch-results.txt"
} finally { Pop-Location }
```

| Thao tác trong game | Kết quả mong đợi |
|---|---|
| Mở và đóng từ thư mục do lệnh tạo | Splash chuyển sang đăng nhập, cửa sổ đóng bình thường, mã thoát 0, không sinh SQLite. |
| Guest | Classic, Custom và Training chơi được. Guest không có lưu lâu dài, Shop hoặc Quản trị. Thử mở ô và cắm cờ. |
| PLAYER | Tạo tài khoản, đăng nhập, đổi Việt/Anh, chơi một ván Classic và kiểm lịch sử. Mở một ván khác, lưu, quay ra, chọn Tiếp tục hoặc Thư viện và đối chiếu các ô đã mở/cờ. |
| Adventure và Replay | Thắng màn đầu theo mục tiêu kho báu, chìa khóa và cửa thoát để có Gold. Mua vật phẩm trong Shop, xác nhận số lượng ở Túi đồ. Dùng trong ván Adventure khi đủ điều kiện, lưu và mở lại. Replay có tiến/lùi, tua timeline và không trừ thêm đồ hoặc cấp thêm thưởng. Nếu thử bình hồi phục, phải mất HP trước khi dùng. |
| Admin | Đăng xuất PLAYER và đăng nhập Admin thử. Mở Dashboard và tab Sao lưu/Khôi phục, lưu backup vào đường dẫn `$archives` đã in. PLAYER không mở được Quản trị. |
| Restore một lần, sau hai launcher | Chọn bản backup của fixture và xác nhận. Kiểm generation 0 → 1, mở lại launcher, đăng nhập lại và đối chiếu slot, số dư và Túi đồ. Ghi launcher thực hiện Restore. |

## 5. Kiểm âm thanh trong cả JAR và EXE

Mở **Âm thanh / Sound** trên màn chính. Ghi tên thiết bị đang dùng, giữ nguyên âm lượng Windows và ghi nhận bằng tai nghe hoặc loa. Chờ đủ thời gian để nghe qua điểm lặp.

| Thao tác | Kết quả mong đợi |
|---|---|
| Bật Âm thanh và Nhạc, đặt 60 / 70 / 40 cho tổng, hiệu ứng, nhạc nền | Nghe Menu khoảng 15 giây, qua ít nhất hai vòng và chỉ có một track. |
| Menu → Classic → Menu | Classic dừng nhạc Menu, vẫn nghe cue mở ô hoặc cắm cờ. Về Menu chỉ có một track. |
| Menu → Adventure → Menu, lặp ba lần | Adventure có track riêng, lặp liên tục. Về Menu, track Adventure dừng. |
| Tổng 60 → 0 → 60, hiệu ứng 70 → 0 → 70, nhạc nền 40 → 0 → 40 | Tổng tác động cả hai kênh. Hiệu ứng bằng 0 chỉ tắt cue. Nhạc nền bằng 0 chỉ tắt nhạc. |
| Tắt Nhạc rồi bật lại, sau đó tắt Âm thanh | Tắt Nhạc vẫn nghe cue. Bật lại có một track. Tắt Âm thanh dừng cả hai. |
| Lưu và mở lại | Đăng nhập PLAYER, lưu 45 / 65 / 25 và ghi trạng thái hai công tắc. Đóng app, xác nhận tiếng dừng, mở lại và đăng nhập cùng tài khoản. Cả giá trị và công tắc phải khớp. |

## 6. Thu bằng chứng và dừng instance

Điền checklist bên dưới thành `evidence/checklist.md`. Giữ `environment.txt`, `integrity.txt`, `grants.txt`, `jar-ready.txt` và `launch-results.txt`. `jar-stderr.local.txt` chỉ để xem tại máy thử. Nếu có lỗi, trích mã hoặc dòng đã rà, ghi bước tái hiện và đã xảy ra ở JAR hay EXE. Khi gửi ảnh, che thông tin cá nhân, nội dung profile và đường dẫn chứa tên người dùng. Không gửi nguyên `.cache\`, datadir, archive, profile, truststore, private key hoặc log tạo MySQL.

```powershell
& "$mysqlBin\mysqladmin.exe" "--defaults-file=$fixture\root.cnf" --host=127.0.0.1 --port=33531 --protocol=TCP shutdown
if ($LASTEXITCODE -ne 0) { throw 'Fixture shutdown failed' }
```

## Mẫu checklist gửi lại

- Ngày/giờ và mã máy thử hoặc tên VM.
- Windows edition, build và kiến trúc. Ghi máy Windows sạch, VM mới hay máy đã được sử dụng.
- Tên thiết bị âm thanh, loại loa/tai nghe, mức âm lượng Windows.
- SHA-256 ZIP đã nhận, kết quả kiểm 185 file, JDK và MySQL đã dùng.
- Ghi **Đạt**, **Lỗi** hoặc **Chưa kiểm** ở từng cột. Với Lỗi hoặc Chưa kiểm, ghi lý do và bằng chứng.

| Hạng mục | JAR | EXE | Ghi chú / file bằng chứng |
|---|---|---|---|
| Fixture 33531, ACL, bootstrap và TLS/grant | | | |
| READY, Splash, đóng exit 0, CWD không có SQLite | | | |
| CA sai bị từ chối | | | JAR xem `grants.txt`, EXE ghi exit 1 |
| Guest ba mode và hạn quyền | | | |
| PLAYER, ngôn ngữ, Classic, History, Save/Load | | | |
| Shop, Inventory, Adventure và Replay không ghi thêm | | | |
| Admin Dashboard và Backup | | | |
| Restore một lần, generation 1 và đăng nhập lại | | | |
| Menu lặp, Adventure lặp, Classic dừng nhạc | | | |
| Mức tổng, hiệu ứng, nhạc nền và hai công tắc | | | |
| Đóng không còn tiếng, mở lại giữ âm lượng | | | |

D-02 chỉ được chốt khi bằng chứng Windows sạch và kiểm nghe đạt. Giữ lại kết quả thực tế nếu có sai lệch để đối chiếu, chưa chuyển sang 10B.3.
