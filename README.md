# Ourcraft

Game voxel 3D viết bằng Java 17 và libGDX 1.13.1.

## Yêu cầu và cách chạy

Cần cài sẵn JDK 17 trở lên. Chạy trực tiếp bằng Gradle Wrapper:

```bash
./gradlew run
```

Trên Windows dùng `gradlew.bat`:

```bat
gradlew.bat run
```

Để đóng gói file JAR:

```bash
./gradlew build
```

Khi chạy file JAR rời từ `build/libs/`, cần đặt thư mục `resourcepacks/` nằm cạnh file JAR để game nạp được texture, âm thanh và font chữ.

## Điều khiển cơ bản

| Phím | Chức năng |
| --- | --- |
| `W`, `A`, `S`, `D` | Di chuyển |
| `Space` | Nhảy, bơi lên (nhấn đúp để bật/tắt bay ở chế độ Creative) |
| `Left Shift` | Rón rén trên mặt đất, hạ độ cao khi đang bay |
| `Left Ctrl` | Chạy nhanh, bơi nhanh dưới nước |
| `Chuột trái` / `Chuột phải` | Đào khối, đánh / đặt khối, dùng vật phẩm |
| `1` - `9` hoặc cuộn chuột | Chọn ô trên Hotbar |
| `E` | Mở hoặc đóng túi đồ |
| `Q` / `Ctrl + Q` | Vứt 1 vật phẩm / cả stack |
| `F1` | Đổi tốc độ di chuyển trong Creative |
| `F2` | Chuyển qua lại giữa Creative và Survival |
| `F3` | Bật/tắt thông số gỡ lỗi |
| `F5` | Đổi góc nhìn (thứ nhất, thứ ba) |
| `F6`, `F7`, `F8` | Đổi thời tiết, chuyển mốc giờ, tua nhanh thời gian |
| `Esc` | Tạm dừng game |

## Cấu trúc thư mục

- `src/main/java/com/voxelgame/`: mã nguồn chính của game (xử lý thế giới, thực thể, vật phẩm, giao diện, đồ họa và âm thanh).
- `resourcepacks/vanilla/`: bộ tài nguyên mặc định gồm texture, âm thanh và font `VT323-Regular.ttf`.
