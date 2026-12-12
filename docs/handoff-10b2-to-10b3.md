# Bàn giao nghiệm thu 10B.2.8 cho 10B.3

Dùng nguyên ứng viên **RC4** ở `target/10b2.8-rc4`. Bản JAR và metadata app-image vẫn mang phiên bản 0.8.0 theo POM. Nhận diện ứng viên bằng checksum cùng thư mục RC4. 10B.3 đã hoàn thiện tài liệu trong khi D-02 chờ nghiệm thu. [Điều kiện chuyển sang 10B.4](handoff-10b3-to-10b4.md)

| Artifact | SHA-256 |
|---|---|
| `minefield-adventure.jar` | `6555562fecf48ed229745fbf943b7411f34c4580cc0bcfbb54387b35d8ace423` |
| `MinefieldAdventure/MinefieldAdventure.exe` | `f920911879c3a325bf823552ecbb9e46c68f16e9403ea82e1fd650e69e9b26d0` |
| `MinefieldAdventure/runtime/lib/modules` | `dc9cb70aa1632ea3706967b4ba61406e26f38a37859876659499f14a53eaa820` |
| `rc4-sha256.txt`, 185 tệp | `1ca4c21fff9e3b404b5aad3dfbe659f9210e1269e218b82af76a3de1f00ecbbd` |

[Trạng thái](../PROJECT_STATUS.md) · [Biên bản](test-results.md) · [Sổ phát hiện](final-audit-findings.md) · [Ma trận](final-audit-requirements-matrix.md)

Khi chuyển cho thành viên nhóm, dùng ZIP độc lập tại `target/10b2.8-rc4-windows-test/` và tài liệu có trong ZIP. Quy trình này dùng đúng RC4 và fixture mới tại máy thử, với checklist kết quả gửi lại. [Hướng dẫn Windows sạch cho thành viên nhóm](windows-clean-test-guide.md)

## 1. Chuẩn bị Windows sạch và kiểm RC4

Dùng máy thứ hai hoặc VM Windows 11 x64 mới cài từ ISO Microsoft. Với VM, bật thiết bị âm thanh ảo, chọn đầu ra máy chủ, đăng nhập desktop tương tác và phát thử âm kiểm tra của Windows. Tạo snapshot sau cài Windows để lặp lại. Ghi loại máy hoặc tên hypervisor, build Windows và thiết bị nghe. Ảnh chụp hiển thị hoặc phép thử máy hiện tại đổi thư mục chạy chỉ là bằng chứng smoke. [ISO chính thức](https://www.microsoft.com/software-download/windows11)

Sao chép workspace nguồn đã rà vào một đường dẫn dễ dùng như `C:\Minefield-RC4`, nguyên thư mục `target/10b2.8-rc4`, `target/10b2.8-acceptance` và ZIP JDK Temurin 17.0.21.1+2 Windows x64. Cần MySQL Server 8.0 và OpenSSL, dùng bộ công cụ trong máy thử. Maven chỉ cần khi lặp ca legacy. Không mang profile `.local.properties`, CA riêng, dữ liệu người chơi hoặc backup phát hành sang VM. Dùng tài khoản Windows thường sẽ vận hành game cho toàn bộ phép thử. [ZIP và checksum chính thức](https://github.com/adoptium/temurin17-binaries/releases/expanded_assets/jdk-17.0.21.1%2B2)

Mở PowerShell tại gốc workspace mới. Các bước 1–5 dùng cùng terminal.

```powershell
$ErrorActionPreference = 'Stop'
$workspace = (Get-Location).Path
$candidate = (Resolve-Path 'target/10b2.8-rc4').Path
$manifest = (Resolve-Path 'target/10b2.8-acceptance/rc4-sha256.txt').Path
$expectedManifest = '1ca4c21fff9e3b404b5aad3dfbe659f9210e1269e218b82af76a3de1f00ecbbd'
if ((Get-FileHash -LiteralPath $manifest).Hash -ne $expectedManifest) { throw 'RC4 manifest mismatch' }
$entries = @(Get-Content -LiteralPath $manifest)
if ($entries.Count -ne 185 -or @(Get-ChildItem -LiteralPath $candidate -Recurse -File -Force).Count -ne 185) {
    throw 'Unexpected RC4 file count'
}
foreach ($entry in $entries) {
    $name, $hash = $entry -split ' ', 2
    if ((Get-FileHash -LiteralPath (Join-Path $candidate $name)).Hash -ne $hash) { throw "RC4 SHA-256 mismatch $name" }
}
Get-CimInstance Win32_OperatingSystem | Select-Object Caption, Version, BuildNumber, OSArchitecture
Get-Command java.exe -ErrorAction SilentlyContinue | Select-Object Source
Get-Content -LiteralPath "$candidate/MinefieldAdventure/runtime/release" | Select-String 'JAVA_VERSION=|MODULES='
$zip = (Resolve-Path -LiteralPath (Read-Host 'Duong dan ZIP Temurin 17.0.21.1+2')).Path
if ((Get-FileHash -LiteralPath $zip).Hash -ne 'eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87') {
    throw 'Temurin ZIP mismatch'
}
$scratch = New-Item -ItemType Directory -Force 'target/10b28-operator'
Expand-Archive -LiteralPath $zip -DestinationPath $scratch.FullName
$jdk = Join-Path $scratch.FullName 'jdk-17.0.21.1+2'
$java = Join-Path $jdk 'bin/java.exe'
& $java -version
```

Để thử tính di động của EXE, giữ JDK giải nén ngoài PATH. Script fixture dùng đường dẫn tuyệt đối và EXE dùng runtime kèm trong app-image.

## 2. Khởi tạo MySQL thử và Admin

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-mysql-release-fixture.ps1 -Candidate $candidate -JavaHome $jdk
if ($LASTEXITCODE -ne 0) { throw 'Fixture setup failed' }
$fixture = (Resolve-Path -LiteralPath (Read-Host 'Dan duong dan sau profile= o dong MYSQL_RELEASE_FIXTURE_READY')).Path
New-Item -ItemType Directory -Force -Path "$fixture/route" | Out-Null
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\protect-mysql-archive-directory.ps1 -Directory "$fixture/route/mysql-recovery-protection"
if ($LASTEXITCODE -ne 0) { throw 'Archive ACL setup failed' }
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-mysql-release-grants.ps1 -Fixture $fixture -Candidate $candidate -JavaHome $jdk
if ($LASTEXITCODE -ne 0) { throw 'Fixture grant/TLS check failed' }
& $java -cp "$candidate/minefield-adventure.jar;$candidate/lib/*" com.minefield.database.AdminBootstrap 33531
if ($LASTEXITCODE -ne 0) { throw 'Admin bootstrap failed' }
Join-Path $fixture 'route/mysql-recovery-protection'
```

Đợi `MYSQL_ARCHIVE_ACL_OK`, `MYSQL_RELEASE_LAUNCHER_GRANTS_AND_TLS_OK` và `ADMIN_BOOTSTRAP_OK minefield_adventure`. Bootstrap chạy trong terminal tương tác. Nhập mật khẩu SQL của `minefield_dev` trong `operator.properties` của **fixture này** qua dòng nhắc ẩn, rồi tạo tên và mật khẩu Admin thử.

Nếu thư mục cài khác mặc định, thêm `-MySqlBin <thư-mục-bin-MySQL>` và `-OpenSsl <đường-dẫn-openssl.exe>` vào lệnh tạo fixture. Dùng cùng `-MySqlBin` ở lệnh kiểm grant và sửa `$mysqlBin` ở bước 5.

Các script tự làm phần SQL, nên không cần Workbench. Nếu cần đối soát thủ công trước khi chơi, tạo kết nối Workbench riêng tới **127.0.0.1:33531** bằng tài khoản của fixture. Với runtime và recovery, dùng **Verify Identity** và CA `ca.pem` của fixture. Kiểm tra danh tính và cổng trước, sau đó chọn chạy:

```sql
SELECT @@port AS fixture_port, CURRENT_USER() AS sql_identity;
SHOW SESSION STATUS LIKE 'Ssl_cipher';
SHOW GRANTS FOR CURRENT_USER();
```

Kết quả mong đợi là cổng 33531, danh tính `minefield_release_app@127.0.0.1` hoặc `minefield_release_recover@127.0.0.1`, phiên có cipher và 54 hoặc 29 dòng grant tương ứng. Lưu trạng thái và số dòng, giữ thông tin xác thực trong thư mục ACL. [Hướng dẫn Admin](admin-guide.md)

## 3. Chạy JAR và EXE từ thư mục khác

```powershell
$outside = New-Item -ItemType Directory -Force (Join-Path $env:TEMP 'Minefield-RC4-cwd')
Push-Location -LiteralPath $outside.FullName
try {
    & $java "-Dminefield.mysql.release.home=$fixture" -jar "$candidate/minefield-adventure.jar" --mysql-release-check
    if ($LASTEXITCODE -ne 0) { throw 'JAR READY failed' }
    & $java "-Dminefield.mysql.release.home=$fixture" -jar "$candidate/minefield-adventure.jar"
    "JAR close exit=$LASTEXITCODE"
    $previousOptions = $env:JAVA_TOOL_OPTIONS
    try {
        $env:JAVA_TOOL_OPTIONS = '-Dminefield.mysql.release.home="' + $fixture + '"'
        $exe = "$candidate/MinefieldAdventure/MinefieldAdventure.exe"
        $probe = Start-Process -FilePath $exe -ArgumentList '--mysql-release-check' -Wait -PassThru
        if ($probe.ExitCode -ne 0) { throw 'EXE READY failed' }
        $app = Start-Process -FilePath $exe -Wait -PassThru
        "EXE close exit=$($app.ExitCode)"
        $env:JAVA_TOOL_OPTIONS = '-Dminefield.mysql.release.home="' + (Join-Path $fixture 'untrusted') + '"'
        $probe = Start-Process -FilePath $exe -ArgumentList '--mysql-release-check' -Wait -PassThru
        if ($probe.ExitCode -ne 1) { throw 'EXE did not reject untrusted CA with exit 1' }
    } finally {
        $env:JAVA_TOOL_OPTIONS = $previousOptions
    }
    & $java "-Dminefield.mysql.release.home=$fixture/untrusted" -jar "$candidate/minefield-adventure.jar" --mysql-release-check
    if ($LASTEXITCODE -ne 1) { throw 'JAR did not reject untrusted CA with exit 1' }
    Get-ChildItem -Recurse -File -Include '*.db','*.sqlite','*.sqlite3'
} finally {
    Pop-Location
}
```

Trong lúc cửa sổ JAR hoặc EXE đang mở, làm checklist sau và đánh dấu từng cột. Đóng bằng nút X sau khi hoàn tất để lệnh chạy launcher kế tiếp. Dùng hai tên PLAYER thử khác nhau để kiểm đăng ký trên cả hai launcher. Thực hiện Restore cuối cùng, một lần trên fixture, sau khi đã kiểm hai launcher. Sau Restore, mở lại và ghi catalog READY là `minefield_adventure_restore_release_candidate` cùng generation 1 trong tab Sao lưu/Khôi phục.

| Thao tác | Kết quả mong đợi | JAR | EXE |
|---|---|---|---|
| Mở và đóng | Splash chuyển sang màn đăng nhập, thoát bình thường. CWD thử không có SQLite. | — | — |
| Guest | Classic/Custom/Training mở được, không có lưu lâu dài, Shop hay Quản trị. | — | — |
| Player | Đăng ký được PLAYER, đăng nhập, đổi Việt/Anh, chơi ván và xem lịch sử. | — | — |
| Adventure | Mua vật phẩm, kiểm Inventory, dùng trong Adventure, Save/Load và Replay. Replay không trừ thêm đồ. | — | — |
| Admin | Đăng nhập, mở Dashboard và Sao lưu/Khôi phục. Lưu archive vào `$fixture/route/mysql-recovery-protection`. PLAYER không vào được. | — | — |
| Restore một lần | Xác nhận archive đúng, chuyển generation 0 → 1, đăng nhập lại, đối chiếu slot, số dư và biên nhận. Ghi launcher dùng để Restore. | — | — |

## 4. Nghe âm thanh trong hai launcher

Mở **Âm thanh / Sound** ở màn chính. Giữ mức âm lượng hệ điều hành cố định, nghe bằng cùng loa hoặc tai nghe và ghi tên thiết bị. Chạy từng bước ở cả JAR và EXE.

| Thao tác | Dấu hiệu đạt |
|---|---|
| Bật Âm thanh và Nhạc, đặt Master 60, Hiệu ứng 70, Nhạc nền 40 | Menu có nhạc. Nghe khoảng 15 giây để qua ít nhất hai vòng, không ngắt dài hoặc phát chồng. |
| Menu → Classic → Menu | Nhạc Menu dừng trong bàn Classic, vẫn nghe cue mở ô/cắm cờ. Menu có lại nhạc sau khi về. |
| Menu → Adventure → Menu, lặp ba lần | Adventure phát track riêng. Nghe qua điểm lặp. Khi quay về chỉ còn một track Menu. |
| Đổi riêng từng thanh | Master 60 → 0 → 60 tác động cả hai kênh. Hiệu ứng 70 → 0 chỉ tắt cue. Nhạc nền 40 → 0 chỉ tắt nhạc. Sau mỗi test trả về giá trị trước. |
| Đổi công tắc | Tắt **Nhạc** vẫn nghe cue, bật lại có đúng một track. Tắt **Âm thanh** làm cả hai im. |
| Lưu cấu hình và mở lại | Khi đăng nhập PLAYER, lưu một bộ giá trị dễ nhận biết như 45/65/25. Đóng rồi đăng nhập lại, ba giá trị và công tắc được giữ, không có âm thanh còn phát từ phiên trước. |

Gửi kết quả JAR/EXE và âm thanh từng hàng, Windows build, thiết bị đầu ra, checksum và mã thoát. Ghi bước nào lỗi hoặc không kiểm được. **D-02 vẫn mở** đến khi biên bản này đạt.

| Điều kiện đóng D-02 | Trạng thái hiện tại |
|---|---|
| Java 17 Windows x64 được ghim, ZIP sai bị từ chối trước build, nguồn và license khớp RC4 | Đạt, checksum và hồ sơ nguồn đã lưu. |
| RC4 mở GameFrame, kết nối fixture TLS chuẩn, từ chối CA sai và giữ dữ liệu SQLite/MySQL | Đạt trên máy kiểm qua smoke, hồi quy và fixture 33531. |
| Mixer thực lặp Menu/Adventure, đổi scene, thay gain, mute và giải phóng line | Đạt qua probe trên máy kiểm. |
| JAR/EXE chạy trên Windows sạch, nghe nhạc/cue khi chuyển scene, lưu âm lượng sau mở lại | Chờ biên bản các bước 1–4. |

## 5. Dừng fixture thủ công và lặp ba ca legacy khi cần

```powershell
$mysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
& "$mysqlBin/mysqladmin.exe" "--defaults-file=$fixture/root.cnf" --host=127.0.0.1 --port=33531 --protocol=TCP shutdown
if ($LASTEXITCODE -ne 0) { throw 'Fixture shutdown failed' }
```

Ba ca 11A.5b/c có fixture **riêng** trên loopback 33532. Script tạo datadir mới, cấu hình ACL của owner, import snapshot SQLite tổng hợp đã dùng ở 11A.5a và tự dừng instance sau khi chạy. Không dùng profile 33531 hay cổng 3306. Workbench không cần cho nhóm này.

```powershell
Set-Location -LiteralPath $workspace
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\test-mysql-legacy-recovery.ps1 -FixtureSqlite target/10b2.8-acceptance/legacy-fixture.db -JavaHome $jdk -Candidate $candidate -Maven mvn.cmd
```

Maven cần cache sẵn hoặc mạng cho phụ thuộc. Nếu đã có cache, thêm `-MavenRepository <thư-mục-kho-Maven>` để chạy offline. Kết quả đạt là `Tests run: 3, Failures: 0, Errors: 0, Skipped: 0` và `MYSQL_LEGACY_FIXTURE_OK`. Chạy lại script tạo cặp catalog trống khác. Tệp SQLite phải là snapshot tổng hợp của bộ thử, SHA-256 `6a2de54cd3af9a3d03c5e74e125aba35e2767cbc94dddc4ac97c2e55f7c292c6`.

## 6. Bộ nguồn và điều kiện phát hành

Đặt bộ nguồn tương ứng bên cạnh gói binary khi phân phối. Hồ sơ nguồn ở `target/10b2.8-corresponding-source`, gồm nguồn OpenJDK, script build Temurin đúng commit, bộ nguồn Connector/J và văn bản giấy phép. Duy trì quyền tải đồng thời, lưu checksum và nguồn theo đúng RC4. [Hồ sơ nguồn và checksum](rc4-source-distribution.md) · [Thông báo bên thứ ba](../THIRD_PARTY_NOTICES.md)

```powershell
$source = (Resolve-Path 'target/10b2.8-corresponding-source').Path
$sums = Join-Path $source 'SHA256SUMS.txt'
if ((Get-FileHash -LiteralPath $sums).Hash -ne 'e09d3bac23e2a40001a0bba1bd7c9d02f17a1eee8db5f9b62a79217a7be723d6') {
    throw 'Corresponding-source manifest mismatch'
}
foreach ($row in Get-Content -LiteralPath $sums) {
    $hash, $file = $row -split '  ', 2
    if ((Get-FileHash -LiteralPath (Join-Path $source $file)).Hash -ne $hash) { throw "Source SHA-256 mismatch $file" }
}
```

Giữ chênh lệch R16. Undo/Redo cho Custom/Training có tài khoản dừng ở terminal, khách vẫn luyện trong RAM. Giữ R32. Dấu hỏi mặc định áp dụng cho bàn Custom/Training tự do mới. Archive Adventure v4 cần codec của ứng viên. Giữ bản backup cũ khi cần quay lại 0.8.0. [Backup và Restore](mysql-backup-restore.md)

Nếu một lần tái dựng cần thiết về sau, dùng Maven Java 17 với `-Dminefield.build.directory=target/<build-mới> clean package` và chạy `scripts/package-windows.ps1 -JdkArchive $zip -BuildDirectory target/<build-mới> -Destination target/<đích-mới>`. Ghi checksum ứng viên mới và lặp các bằng chứng liên quan. Checklist này áp dụng cho RC4 hiện có.
