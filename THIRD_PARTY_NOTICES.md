# Thành phần bên thứ ba

## Driver MySQL của nền tảng 11A.2

Oracle MySQL Connector/J 9.7.0, Maven com.mysql:mysql-connector-j, phân phối Community theo GPLv2 và Universal FOSS Exception theo `LICENSE` trong chính JAR. Maven cũng giải quyết com.google.protobuf:protobuf-java:4.31.1, giấy phép BSD-3-Clause. Ứng viên 10B.2.8 kèm toàn văn Protobuf trong `licenses/Protobuf-4.31.1-LICENSE.txt` ở gói rời và `app/licenses/` ở app-image. [Nguồn Connector/J 9.7.0](https://github.com/mysql/mysql-connector-j/tree/9.7.0) · [Ngoại lệ phân phối](https://www.mysql.com/about/legal/licensing/foss-exception/) · [Giấy phép Protobuf v31.1](https://raw.githubusercontent.com/protocolbuffers/protobuf/v31.1/LICENSE).

19 WAV của 0.7.0 là tài nguyên gốc do `scripts/GenerateAudio.java` tổng hợp. Tác giả là nhóm dự án Minefield Adventure. Bộ WAV được phân phối cùng dự án, dùng Java Sound trong runtime OpenJDK và không lấy mẫu từ nguồn bên ngoài. [Danh mục](docs/file-index.md#audio-và-thông-báo-10a2b).

Không chép mã, binary, nhạc, sprite hay biểu trưng từ các game khảo sát. Các liên kết commit và quyền quan sát được trong docs/research.md và docs/references.md. Đồ họa bàn chơi được vẽ bằng Java 2D.

| Thành phần | Bản / chủ dự án | Giấy phép và phạm vi |
|---|---|---|
| FlatLaf | 3.5.4, FormDev Software GmbH | [Apache-2.0](https://github.com/JFormDesigner/FlatLaf/blob/3.5.4/LICENSE), look and feel khi chạy. |
| SQLite JDBC | 3.46.1.0, Xerial | [Apache-2.0 và thông tin SQLite](https://github.com/xerial/sqlite-jdbc/tree/3.46.1.0), driver JDBC và native library đi kèm. |
| Gson | 2.11.0, Google | [Apache-2.0](https://github.com/google/gson/tree/gson-parent-2.11.0), codec JSON cho các record snapshot và journal v1. |
| Error Prone annotations | 2.27.0, Google | [Apache-2.0](https://github.com/google/error-prone/tree/v2.27.0), phụ thuộc annotation của Gson. |
| SLF4J API và Simple | 1.7.36, QOS.ch | [MIT](https://www.slf4j.org/license.html), ghi log cho JDBC. |
| MySQL Connector/J | 9.7.0, Oracle | GPLv2 và Universal FOSS Exception, `LICENSE` trong JAR. |
| Protobuf Java | 4.31.1, Google | BSD-3-Clause, `licenses/Protobuf-4.31.1-LICENSE.txt`. |
| Runtime OpenJDK của ứng viên 10B.2.8 | Eclipse Adoptium Temurin 17.0.21.1+2, Windows x64 | GPLv2 với Classpath Exception. Giữ `runtime/legal` do jlink sinh theo module. [Giấy phép Adoptium](https://adoptium.net/docs/faq) · [Bản phát hành và mã nguồn tương ứng](https://github.com/adoptium/temurin17-binaries/releases/tag/jdk-17.0.21.1%2B2). |
| JUnit Jupiter/Platform | 5.11.0 / 1.11.0, JUnit Team | [EPL-2.0](https://junit.org/junit5/docs/5.11.0/user-guide/), chỉ trong test, cùng các phụ thuộc test của nền tảng. |

Bản đóng gói dùng các JAR phụ thuộc nguyên gốc đặt cạnh JAR chính để giữ cả binary native và các thông báo giấy phép bên trong. JFreeChart thuộc thiết kế giai đoạn thống kê. Khi thêm thư viện/tài nguyên, cập nhật bảng với phiên bản, chủ sở hữu, đường dẫn giấy phép và các file sử dụng trước khi phân phối.

FlatLaf có META-INF/LICENSE. SQLite JDBC có LICENSE và LICENSE.zentus trong META-INF/maven/org.xerial/sqlite-jdbc. Bản MIT nguyên văn cho cả hai JAR SLF4J ở licenses/SLF4J-LICENSE.txt, lấy từ [tag v_1.7.36 của QOS.ch](https://github.com/qos-ch/slf4j/blob/v_1.7.36/LICENSE.txt). Khi phân phối JAR/lib riêng phải kèm thư mục licenses và file này.

Phân phối bản Apache License 2.0 trong licenses/Apache-2.0.txt cùng cả hai JAR Google. Solver và No Guess do dự án tự triển khai.

Khi phân phối binary ngoài nhóm, đặt mã nguồn tương ứng của Connector/J 9.7.0 và Temurin 17.0.21.1+2 cùng kênh tải gói, kèm hướng dẫn dựng và toàn bộ nội dung giấy phép của từng thành phần. Dùng `OpenJDK17U-jdk-sources_17.0.21.1_2.tar.gz` trên release Temurin đã dẫn, SHA-256 `8f1f079f28e006318c4f79f0736dbc1300cb4a07f8b7e3ff4d8efc3ef914ea73`. Kiểm điều khoản trong bản LICENSE và phương thức cung cấp nguồn trước khi công bố; liên kết upstream ở đây dùng để nhận diện nguồn phiên bản. [Tài sản release Temurin](https://github.com/adoptium/temurin17-binaries/releases/expanded_assets/jdk-17.0.21.1%2B2).

Nguồn upstream, commit script dựng, giấy phép và checksum tương ứng với RC4 đã được gom thành bộ nguồn riêng. Bản notices trong RC4 vẫn là bản đi kèm gần nhất tại thời điểm đóng gói. [Hồ sơ nguồn RC4](docs/rc4-source-distribution.md)

Mốc 7A dùng lại Gson 2.11.0 để đọc catalog và archive Adventure. Năm layout, kiểu nhân vật, ký hiệu trên lưới và ảnh chụp Swing do dự án tạo. Bản 0.3.0 tiếp tục phân phối sáu JAR runtime và các giấy phép nêu trên.

Bản 0.4.0 dùng cùng sáu thư viện runtime. Nhóm Minefield Adventure tự thiết kế 25 layout bổ sung, viết tên và mô tả song ngữ. Hai ảnh campaign.png và caldera.png chụp trực tiếp cửa sổ Swing trong kiểm thử. Bản phân phối kèm giấy phép của các JAR và thư mục runtime/legal của Java.

Bộ PNG/ICO 10A.1 là đồ họa gốc của Minefield Adventure sinh bằng Java 2D từ `scripts/GeneratePixelArt.java`. Quy trình tái tạo và danh mục tài nguyên ở [hướng dẫn tài nguyên](docs/assets-guide.md). Thư viện và giấy phép đi kèm ứng dụng áp dụng theo bảng trên.
