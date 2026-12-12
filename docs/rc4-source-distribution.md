# Mã nguồn tương ứng của RC4

Bộ nguồn chuẩn bị tại `target/10b2.8-corresponding-source`. Đặt bộ nguồn cạnh binary ở cùng nơi tải cùng với `SHA256SUMS.txt`. Giữ các archive upstream nguyên vẹn, thư mục `licenses/`, `Temurin-runtime-legal/` và `THIRD_PARTY_NOTICES.md`. Hồ sơ này dùng phương án cung cấp trực tiếp nguồn tương ứng cùng bản binary. [GPLv2 §3](https://www.gnu.org/licenses/old-licenses/gpl-2.0.html)

| Tệp | Cách đối chiếu | SHA-256 |
|---|---|---|
| `mysql-connector-j-9.7.0.tar.gz` | Archive Oracle chứa `src/`, `build.xml`, `LICENSE` và JAR. JAR trong archive trùng byte với JAR Connector/J của RC4. | `53d8fdf1b9b8040907cecd470bf3333af96b00371d74dbe4230a15c58f0cb310` |
| `OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz` | Archive nguồn từ release Temurin. SHA-256 khớp mục nguồn ứng với runtime 17.0.21.1+2. | `8f1f079f28e006318c4f79f0736dbc1300cb4a07f8b7e3ff4d8efc3ef914ea73` |
| `temurin-build-8d9fd6fa.tar.gz` | Script build từ commit `8d9fd6fa96e5066571a13823b07c2934e5958d8b` khớp `BUILD_SOURCE` trong tệp release của JDK. | `0c9489a96b3c58c463327af7b33c147f2855da79a032ccad7aca2b9f377e5eea` |

[Archive Oracle](https://cdn.mysql.com/Downloads/Connector-J/mysql-connector-j-9.7.0.tar.gz) · [Nguồn chính thức Temurin](https://github.com/adoptium/temurin17-binaries/releases/expanded_assets/jdk-17.0.21.1%2B2) · [Commit script build](https://github.com/adoptium/temurin-build/tree/8d9fd6fa96e5066571a13823b07c2934e5958d8b)

## Đối chiếu trước khi bàn giao binary

1. So SHA-256 của các archive với bảng trên và so toàn bộ thư mục với `SHA256SUMS.txt`. Sao chép nguyên app-image để giữ `runtime/legal`. JAR rời đi cùng `lib/`, `licenses/` và notices. Tệp `Connector-J-9.7.0-LICENSE.txt` là bản Oracle kèm GPLv2 và Universal FOSS Exception. [Thông báo bên thứ ba](../THIRD_PARTY_NOTICES.md) · [Ngoại lệ Oracle](https://www.mysql.com/about/legal/licensing/foss-exception/)
2. Với Connector/J, giải nén archive và dùng `build.xml` cùng chỉ dẫn Ant upstream. Với Temurin, giữ script build và cây OpenJDK cùng phiên bản. `doc/building.md` trong archive OpenJDK và README của đúng commit build mô tả môi trường dựng. Script dự án ghim ZIP Temurin Windows x64 trước khi dùng jpackage để tạo runtime của app-image. Hai thành phần upstream được đối chiếu phiên bản và nội dung phát hành. Chưa tái biên dịch chúng từ mã nguồn tại checkpoint này. [Dựng Connector/J](https://dev.mysql.com/doc/connector-j/en/connector-j-installing-source.html) · [Script đóng gói RC4](../scripts/package-windows.ps1)
3. Đặt nguồn và binary cạnh nhau theo phiên bản trên kênh phân phối khi được duyệt. Lưu thông tin nguồn, checksum và văn bản giấy phép. Người phụ trách xác nhận quyền công bố mã và tài nguyên do nhóm sở hữu trước khi phát hành công khai. Thư mục nghiệm thu chỉ chứa dữ liệu thử tổng hợp. Profile có mật khẩu, private key, database phát hành và archive của người chơi phải ở ngoài bộ phân phối.
