# Lịch Thái Đen (ứng dụng Android)

Đồng hồ, âm lịch Việt Nam và lịch Thái Đen (chu kỳ 10 ngày Mự, mốc 20/12/2026 là Mự Pấc),
kèm widget trong suốt và nhắc sự kiện.

- Yêu cầu: Android 8.0 (API 26) trở lên. Không dùng thư viện ngoài. Ngôn ngữ: Java.
- Phần tính lịch và quyết định nhắc nằm trong `LichCore`, `EventModel`, `ReminderPlan`: thuần Java, không phụ thuộc Android.

## Widget

Nền trong suốt. Giờ to ở bên trái. Bên phải, mỗi dòng một thông tin:
thứ ngày tháng, âm lịch, lịch Thái Đen. Bấm vào widget để mở ứng dụng, màn hình tự cuộn tới phần đặt sự kiện.
Thêm widget: nhấn giữ màn hình chính, chọn Widget, tìm "Lịch Thái Đen".

## Đặt sự kiện

1. Chọn lịch dùng để lặp: Âm lịch hoặc Lịch Thái Đen.
2. Chọn chu kỳ nhắc:
   - Một lần: chỉ nhắc cho đúng ngày đã chọn.
   - Lặp theo chu kỳ: với Lịch Thái Đen là mỗi 10 ngày vào đúng Mự của ngày đã chọn;
     với Âm lịch là mỗi năm vào đúng ngày và tháng âm lịch của ngày đã chọn.
3. Chọn ngày (ứng dụng cho biết ngày đó là Mự gì và âm lịch bao nhiêu), đặt tên, bấm Thêm sự kiện.

Mỗi lần xảy ra được nhắc hai lần lúc 08:00 giờ Việt Nam: một ngày trước và đúng ngày.
Sự kiện lặp vào ngày 30 âm lịch sẽ rơi vào ngày cuối tháng khi tháng đó chỉ có 29 ngày.
Sự kiện lặp theo âm lịch chỉ xét tháng thường, không xét tháng nhuận.

## Đồng hồ

Chọn 24 giờ hoặc 12 giờ, và múi giờ (mặc định giờ Việt Nam; có giờ quốc tế UTC, Tokyo, Paris, New York).
Các dòng ngày trên widget và trong ứng dụng theo múi giờ đã chọn. Nhắc sự kiện luôn theo giờ Việt Nam.

## Build bằng GitHub Actions (không cần cài gì)

Giải nén, đưa toàn bộ nội dung thư mục này (kể cả thư mục `.github`) lên gốc của một kho GitHub.
Vào tab Actions, chạy "Build APK" (tự chạy mỗi lần push), chờ vài phút rồi tải
`LichThaiDen-debug-apk` ở cuối trang kết quả. Giải nén ra file `app-debug.apk`, chép vào điện thoại và mở để cài
(cần cho phép cài ứng dụng từ nguồn này). Nếu bạn đã có file workflow riêng thì không cần dùng file này.

## Build bằng Android Studio

File > Open, trỏ tới thư mục này, chờ Gradle Sync, rồi Run hoặc Build > Build APK(s).
Hoặc dòng lệnh: `gradle assembleDebug` với Gradle 8.7 trở lên (cần Android SDK và `ANDROID_HOME`).

## Giới hạn cần biết

- Thông báo dùng báo thức không chính xác tuyệt đối, có thể trễ vài phút khi máy ở chế độ tiết kiệm pin.
  Một số hãng máy (Xiaomi, Oppo, Vivo, Huawei...) có thể chặn ứng dụng chạy nền. Nếu không nhận được nhắc,
  hãy cho phép "Tự khởi động" và tắt tối ưu hóa pin cho ứng dụng.
- Ứng dụng xin quyền thông báo ở lần thêm sự kiện đầu tiên (Android 13 trở lên). Nếu từ chối, sẽ không có thông báo.
- Lịch Thái chỉ là phép đếm tuần hoàn 10 ngày từ mốc 20/12/2026, không phản ánh các biến thể theo vùng.
