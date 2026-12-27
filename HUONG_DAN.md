# One Block Random (Minecraft 1.20.1, Forge)

## Build ra file mod (Windows)
1. Cài JDK 17 (ví dụ Temurin 17 tại adoptium.net).
2. Giải nén thư mục này, bấm đúp `BUILD.bat`. Lần đầu cần mạng và chạy khá lâu.
3. File mod nằm ở `build/libs/oneblock-1.20.1-1.0.0.jar`.

Mac/Linux: chạy `sh gradlew build`.

## Cài và chơi
1. Cài Forge 1.20.1 (bản 47.x), chép file jar vào thư mục `mods`.
2. Tạo thế giới mới, tab World, mục World Type chọn **One Block**.
3. Server riêng: trong `server.properties` đặt `level-type=oneblock\:oneblock`.

## Luật chơi
- Tầng 1: đập 10 khối đất.
- Rương xuất hiện dưới chân: cúp kim cương, rìu kim cương, kiếm/xẻng/cuốc đá, giáp xích, bánh mì, đuốc, bàn chế tạo, lò, cây non, bột xương, 2 xô nước.
- Đập rương để sang tầng 2: khối ngẫu nhiên, 50% rơi thêm một đồ ngẫu nhiên. Đồ còn trong rương sẽ rơi ra.
- Mọi khối/đồ có tỉ lệ ngang nhau, kể cả của mod khác.

## Chỉnh sửa
File `config/oneblock-common.toml`: số khối đất, tỉ lệ rơi đồ, keepInventory, danh sách chặn.
Gặp khối lỗi: `/oneblock skip` (cần bật cheat).
