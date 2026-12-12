# Hồ sơ ứng viên Minefield Adventure 1.0.0

**Trạng thái 03/12/2026.** Đã dựng ứng viên trong `target/release-1.0.0`. Tên thư mục nhận diện artifact. Công bố chính thức chờ D-02 và phê duyệt của nhóm. [Trạng thái dự án](../PROJECT_STATUS.md) · [Bàn giao 10B.3](handoff-10b3-to-10b4.md)

## Artifact và SHA-256

| Tệp tương đối trong `target/release-1.0.0/` | SHA-256 |
|---|---|
| `minefield-adventure.jar` | `8355eea26447e4e4ea935d12103a5b67e48ed1166d0f3f36f76c71abb49ecfb3` |
| `MinefieldAdventure/MinefieldAdventure.exe` | `cf8494ed21cf1226c352048bcb29955599d758001f3d6b677086d980271ad3ff` |
| `MinefieldAdventure/runtime/lib/modules` | `dc9cb70aa1632ea3706967b4ba61406e26f38a37859876659499f14a53eaa820` |
| `SHA256SUMS.txt` | `972e00f157235bc1845e11a453431812827cb6c80dc57c2141bd1bb3e0a69535` |

Giữ `lib/`, `licenses/` và notices cùng JAR rời. Khi mở hoặc chuyển EXE, giữ nguyên thư mục `MinefieldAdventure/`. Manifest liệt kê **185 file** payload và có thể kiểm như sau từ gốc project.

```powershell
$candidate = (Resolve-Path 'target/release-1.0.0').Path
$sums = Join-Path $candidate 'SHA256SUMS.txt'
if ((Get-FileHash -LiteralPath $sums).Hash -ne '972e00f157235bc1845e11a453431812827cb6c80dc57c2141bd1bb3e0a69535') {
    throw 'Candidate manifest mismatch'
}
foreach ($row in Get-Content -LiteralPath $sums) {
    $hash, $file = $row -split '  ', 2
    if ((Get-FileHash -LiteralPath (Join-Path $candidate $file)).Hash -ne $hash) { throw "SHA-256 mismatch $file" }
}
```

## Đồng bộ RC4 và cổng nghiệm thu

- POM, `Implementation-Version` trong JAR, `ProductVersion` của EXE và `appVersion` của backup mới cùng ghi **1.0.0**. So với RC4, thay đổi mã chính nằm ở `MySqlBackupArchive`. Các mục JAR thay đổi là metadata Maven/manifest và bytecode của lớp archive cùng các lớp lồng. V001, checkpoint và tài nguyên giữ theo baseline.
- Bản 1.0.0 đọc `.mfmysql` ghi 0.7.0/0.8.0 cùng format và schema V001 sau khi xác minh manifest, checksum và nguồn. Bản 0.8.0 từ chối manifest 1.0.0. Adventure Archive v4 vẫn được lưu theo thông số hiệu ứng đã chốt. Bộ đọc 1.0.0 đọc Adventure v1–v4. Khi cần quay về 0.8.0, giữ backup tương thích đã tạo trước đó. [Chính sách archive](mysql-backup-restore.md)
- Hai bố cục có JAR, tám dependency và giấy phép đồng nhất. JAR có 19 WAV và 16 PNG/ICO. 59 file legal runtime và `runtime/lib/modules` khớp bộ đã kiểm. Hai mẫu profile chỉ chứa cấu hình mẫu và mật khẩu trống. Payload không có profile thật, private key, truststore, DB hay backup. [Kiểm giấy phép và mã nguồn tương ứng](rc4-source-distribution.md)
- 25/26 phát hiện đã đóng. R16 giữ giới hạn Undo/Redo sau terminal cho ván tài khoản, R32 giữ mặc định dấu hỏi cho Custom/Training tự do mới. Hồ sơ 38 yêu cầu tiếp tục theo ma trận. [Sổ phát hiện](final-audit-findings.md) · [Ma trận](final-audit-requirements-matrix.md)
- Trước công bố, chạy JAR và EXE **của 1.0.0** trên máy Windows thứ hai hoặc VM Windows sạch. Kiểm SHA-256 theo bảng trên, TLS, mở/đóng GUI, nghe cue và nhạc lặp, đổi cảnh, chỉnh âm lượng và mở lại. Dùng quy trình trong hướng dẫn Windows sạch, thay đường dẫn và hash RC4 bằng ứng viên 1.0.0. Phiên này có smoke trên máy hiện tại. Biên bản Windows sạch và phần nghe trực tiếp còn chờ. Sau đó nhóm đối chiếu kết quả D-02, quyền công bố mã/tài nguyên và nơi cung cấp mã nguồn tương ứng trước khi chốt. [Checklist người vận hành](windows-clean-test-guide.md)

## Chạy và dựng lại cơ sở dữ liệu thử

Mở Windows PowerShell tương tác tại `D:\MinefieldAdventure-MySQL` hoặc gốc project trên máy thành viên. Dùng JDK Temurin 17 x64, MySQL Server 8.0 và OpenSSL. Script dựng MySQL riêng ở loopback 33531, hai catalog V001 mới, CA riêng và grant tương đương release. Đặt `JAVA_HOME` tới JDK trước khi chạy. Với công cụ cài khác mặc định, truyền đường dẫn qua `-MySqlBin` và `-OpenSsl`.

```powershell
$candidate = (Resolve-Path 'target/release-1.0.0').Path
$java = Join-Path $env:JAVA_HOME 'bin/java.exe'
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\start-mysql-release-fixture.ps1 -Candidate $candidate -JavaHome $env:JAVA_HOME
if ($LASTEXITCODE -ne 0) { throw 'Fixture setup failed' }
$fixture = (Resolve-Path (Read-Host 'Dan gia tri profile= sau khi fixture READY')).Path
& $java "-Dminefield.mysql.release.home=$fixture" -jar "$candidate/minefield-adventure.jar" --mysql-release-check
if ($LASTEXITCODE -ne 0) { throw 'MySQL READY failed' }
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\protect-mysql-archive-directory.ps1 -Directory "$fixture/route/mysql-recovery-protection"
if ($LASTEXITCODE -ne 0) { throw 'Archive ACL failed' }
& $java -cp "$candidate/minefield-adventure.jar;$candidate/lib/*" com.minefield.database.AdminBootstrap 33531
```

Bootstrap nhập mật khẩu SQL `minefield_dev` từ profile operator của **fixture** khi được hỏi, rồi tạo tài khoản Admin trong game. Mở Eclipse, import gốc chứa `pom.xml` bằng **Existing Maven Projects**, JavaSE-17 và m2e. Main class là `com.minefield.Main`, để trống Program Arguments để vào game. Đặt VM argument `-Dminefield.mysql.release.home="<đường-dẫn-profile-fixture>"`. Admin đăng nhập ở màn chung rồi mở **Quản trị** trong Hồ sơ. [Hướng dẫn Eclipse từ đầu và danh sách thư mục chuyển máy](eclipse-guide.md)

## Cách dựng ứng viên

Đã dùng Temurin 17.0.21.1+2 và Maven 3.9.11, hai build dir mới. Từ gốc project, chỉ chạy lệnh `clean` với build directory đã chọn. Gói đích phải chưa tồn tại khi tạo lần mới.

```powershell
mvn.cmd '-Dminefield.build.directory=target/10b4-verification' clean test
mvn.cmd '-Dminefield.build.directory=target/build-1.0.0' '-DskipTests' clean package
$jdkArchive = (Resolve-Path (Read-Host 'Duong dan ZIP Temurin 17.0.21.1+2 Windows x64')).Path
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1 -JdkArchive $jdkArchive -BuildDirectory target/build-1.0.0 -Destination target/release-1.0.0
```

[Biên bản kiểm thử và log](test-results.md#10b4--nghiệm-thu-ứng-viên-100)
