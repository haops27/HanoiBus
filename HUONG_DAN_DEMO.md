# HƯỚNG DẪN DEMO ỨNG DỤNG HANOIBUS (TỪNG BƯỚC THEO LUỒNG)

Tài liệu hướng dẫn từng bước để chạy và trình diễn toàn bộ các luồng cơ bản của ứng dụng **HanoiBus** trên Android Emulator hoặc điện thoại thật.

> **Mẹo:** Trước khi bắt đầu buổi demo, bạn có thể tham khảo thêm [Plan/DEMO_SCRIPT.md](Plan/DEMO_SCRIPT.md) để lấy lời dẫn thuyết trình ngắn gọn và câu hỏi Q&A.

---

## 0. Chuẩn bị trước khi Demo

### Bước 0.1 — Cài đặt & reset dữ liệu sạch
Mở **Windows PowerShell** tại thư mục gốc `D:\HanoiBus` và chạy:

```powershell
.\scripts\prepare_demo.ps1
```

Script này sẽ tự động:
1. Build bản `app-debug.apk`.
2. Cài đặt lên Emulator / thiết bị đang kết nối qua `adb`.
3. Xóa sạch dữ liệu cũ (`pm clear com.hanoibus.app`) để app chạy như lần đầu.
4. Cấp sẵn quyền hiển thị thông báo (`POST_NOTIFICATIONS` cho Android 13+).
5. Mở trực tiếp ứng dụng **HanoiBus**.

> Nếu đã build sẵn APK và chỉ muốn reset nhanh giữa 2 lượt demo:
> ```powershell
> .\scripts\prepare_demo.ps1 -SkipBuild
> ```

### Bước 0.2 — Lưu ý nhanh
- Đảm bảo thiết bị có **Wi-Fi/4G** để `osmdroid` tải tile bản đồ Hà Nội (nên mở tab **Bản đồ** 1 lần trước khi demo để bản đồ được lưu cache).
- **Tốc độ xe mô phỏng mặc định:** `3s/trạm`. Nếu cần chạy nhanh hơn khi demo, vào tab **Cá nhân** → mục **Chế độ Demo học phần** → chọn **`2s/trạm`**.
- **Tài khoản mẫu có sẵn:** `demo@hanoibus.vn` / mật khẩu `123456` (thẻ `HN-2026-0001`, số dư `85.000đ`, kèm sẵn 3 thông báo mẫu).

---

## Luồng 1: Khởi động, Đăng ký tài khoản & Tự khởi tạo Thẻ HANOI (`TC-01`)

**Màn hình đi qua:** `Splash` → `Đăng nhập / Đăng ký` → `Trang chủ`

1. Mở ứng dụng **HanoiBus** — quan sát màn hình **Splash** (logo xanh dương, slogan *"Di chuyển thông minh · Kết nối mọi hành trình"*, minh họa Tháp Rùa). App tự chuyển màn hình sau khoảng `1.5 giây` khi SQLite nạp xong dữ liệu 6 tuyến.
2. Tại màn hình **Đăng nhập / Đăng ký**, chuyển sang tab **Đăng ký**.
3. **Kiểm tra lỗi nhập liệu (tuỳ chọn):**
   - Nhập mật khẩu ngắn `123` → bấm **Đăng ký tài khoản** → kiểm tra hiện lỗi *"Mật khẩu phải có ít nhất 6 ký tự"*.
4. **Đăng ký hợp lệ:**
   - **Họ và tên:** `Nguyễn Minh Quân`
   - **Email hoặc Số điện thoại:** `quan@hanoibus.vn`
   - **Mật khẩu:** `123456`
   - Bấm **Đăng ký tài khoản**.
5. **Kết quả cần kiểm tra:**
   - App tự đăng nhập và mở **Trang chủ**.
   - Header hiển thị *"Xin chào, Quân"*.
   - Banner xanh và ô **Thẻ giao thông** hiển thị số dư khởi tạo **`85.000đ`**.
6. *(Kiểm tra lưu phiên — tuỳ chọn):* Đóng hẳn app rồi mở lại → app tự bỏ qua màn Đăng nhập và vào thẳng **Trang chủ**.

> **Lưu ý khi demo nhanh:** Ở bước 2, nếu không muốn gõ form đăng ký, bấm nút **`Vào nhanh bằng tài khoản Demo`** để đăng nhập thẳng vào `demo@hanoibus.vn` (đã có sẵn 3 thông báo mẫu).

---

## Luồng 2: Trang chủ & Tra cứu tuyến đi thẳng + Đảo chiều (`TC-02`)

**Màn hình đi qua:** `Trang chủ` → `Tra cứu tuyến xe`

1. Tại **Trang chủ**, kiểm tra đủ 4 lối tắt chính (**Tra cứu tuyến xe**, **Thẻ giao thông**, **Nạp tiền**, **Lịch sử hành trình**) và thanh Bottom Navigation 4 tab (**Trang chủ**, **Bản đồ**, **Thông báo**, **Cá nhân**).
2. Bấm thanh tìm kiếm *"Tìm điểm đi, điểm đến..."* (hoặc ô **Tra cứu tuyến xe**) để mở màn **Tra cứu tuyến xe**.
3. **Kiểm tra chặn nhập lỗi (tuỳ chọn):**
   - Để trống cả 2 ô và bấm **Tìm kiếm** → hiện cảnh báo *"Vui lòng nhập đầy đủ điểm đi và điểm đến"*.
   - Chọn cả Điểm đi và Điểm đến đều là `Nhổn` → bấm **Tìm kiếm** → hiện lỗi *"Điểm đi và điểm đến không được trùng nhau"*.
4. **Tìm tuyến không dấu:**
   - Chạm ô **Điểm đi**, gõ `nhon` → chọn gợi ý **Nhổn**.
   - Chạm ô **Điểm đến**, gõ `my dinh` → chọn gợi ý **Bến xe Mỹ Đình**.
   - Bấm **Tìm kiếm**.
5. **Kết quả cần kiểm tra:**
   - **Tuyến 32** (nhãn `Nhanh nhất`): `Nhổn → Bến xe Mỹ Đình · ~18 phút · 7.0 km · 7.000đ`.
   - **Tuyến 29** (nhãn `Đi thẳng`): `Nhổn → Bến xe Mỹ Đình · ~22 phút · 7.8 km · 7.000đ`.
6. **Kiểm tra Đảo chiều:**
   - Bấm nút **Đảo chiều (`⇅`)** bên phải khung nhập.
   - Hai ô đổi thành `Bến xe Mỹ Đình` → `Nhổn` và danh sách tự cập nhật lại theo chiều ngược.

---

## Luồng 3: Gợi ý chuyển 1 tuyến, Bản đồ 2 chặng & Chi tiết trạm (`TC-03`)

**Màn hình đi qua:** `Tra cứu tuyến xe` → `Bản đồ` → `Chi tiết tuyến & trạm`

1. Tại **Tra cứu tuyến xe**, nhập **`Nhổn`** → **`Bến xe Yên Nghĩa`** (hoặc xóa ô và bấm chip gợi ý nhanh **`Nhổn → Yên Nghĩa`**) → bấm **Tìm kiếm**.
2. **Kết quả cần kiểm tra:**
   - Hiện thẻ gợi ý **chuyển 1 tuyến** màu vàng nhạt: **`Tuyến 32 → Tuyến 21`** (`Nhổn → Bến xe Giáp Bát → Bến xe Yên Nghĩa`, nhãn `Chuyển 1 tuyến`, giá vé `14.000đ`).
3. Bấm vào thẻ **`Tuyến 32 → Tuyến 21`** để mở **Bản đồ**.
4. **Kiểm tra trên Bản đồ:**
   - Đường vẽ gồm **2 màu rõ rệt**: Chặng 1 (`Tuyến 32`) màu **xanh dương**, Chặng 2 (`Tuyến 21`) màu **vàng cam**.
   - Marker: điểm đi (**xanh lá**), điểm đến (**đỏ**), trạm trung chuyển Giáp Bát (**vàng cam**), các trạm trung gian (**chấm xanh nhỏ**).
   - Bấm thử nút **Re-center** (biểu tượng định vị ở góc phải) để căn lại toàn bộ lộ trình.
5. Bấm **`Xem chi tiết >`** trên Bottom Sheet để mở màn **Chi tiết tuyến & trạm**.
6. **Kiểm tra trên màn Chi tiết tuyến:**
   - Chuyển thử tab **`Chặng 1: Tuyến 32`** ↔ **`Chặng 2: Tuyến 21`**.
   - Chuyển thử **Lượt đi** ↔ **Lượt về** để xem thứ tự trạm đảo chiều.
   - Quan sát các **badge tuyến trung chuyển** (ví dụ `T29 · T34 · T57` tại Bến xe Mỹ Đình, `T21 · T29` tại Giáp Bát).
7. Bấm nút **`Theo dõi hành trình trên bản đồ`** để quay lại bản đồ.

---

## Luồng 4: Mô phỏng xe chạy (Demo Mode), Trừ vé thẻ, Cảnh báo sắp xuống & Lưu lịch sử (`TC-04`)

**Màn hình đi qua:** `Bản đồ` → `Thông báo nổi / Local Notification` → `Lịch sử hành trình`

1. Trên **Bản đồ**, bấm thanh **`Đổi tuyến`** ở phía trên để quay về màn **Tra cứu tuyến xe**.
2. Chọn nhanh **`Nhổn → Mỹ Đình`** → bấm chọn **`Tuyến 32`** (`18 phút · 7.0 km · Vé 7.000đ`).
3. Bấm **`Bắt đầu hành trình`**.
4. Trong hộp thoại hiện ra, bấm **`Thanh toán thẻ (-7.000đ)`**.
   *(Ghi chú: Có thể chọn `Bỏ qua thanh toán (Chỉ xem)` nếu muốn chạy mô phỏng không trừ tiền).*
5. **Kết quả cần kiểm tra khi xe đang chạy:**
   - Số dư thẻ bị trừ ngay `7.000đ` (từ `85.000đ` xuống **`78.000đ`**).
   - Bottom Sheet hiện nhãn xanh **`Đã trừ 7.000đ`** và đổi thành 2 nút **`Tạm dừng`** / **`Kết thúc sớm`**.
   - Icon **xe buýt xanh dương** di chuyển qua từng trạm dọc đường vẽ xanh dương; thanh **Live HUD** phía trên cập nhật tên trạm hiện tại và số trạm còn lại.
6. *(Tuỳ chọn)* Bấm **`Tạm dừng`**, đợi 2 giây rồi bấm **`Tiếp tục`** để xác nhận điều khiển mô phỏng hoạt động mượt.
7. **Chờ tới trạm kế cuối (còn 1 trạm nữa tới Bến xe Mỹ Đình):**
   - Xuất hiện **Banner vàng nổi** trên bản đồ **và** **Local Notification hệ thống**: *"Sắp đến điểm xuống! Còn 1 trạm nữa..."*.
8. **Chờ xe tới trạm đích (`Bến xe Mỹ Đình`):**
   - Xuất hiện hộp thoại **"Hoàn tất hành trình!"**.
   - Bấm **`Xem lịch sử`** để mở màn **Lịch sử hành trình**.
9. **Kiểm tra Lịch sử hành trình:**
   - Thấy chuyến **`Tuyến 32 · Nhổn → Bến xe Mỹ Đình · 7.000đ`** ở đầu danh sách.
   - Bấm thử nút **`Đi lại >`** (nếu muốn) để kiểm chứng mở lại nhanh lộ trình trên bản đồ.

> **Lưu ý:** Nếu chạy thử với lộ trình 2 chặng (`Nhổn → Yên Nghĩa`), khi cách Bến xe Giáp Bát 1 trạm, app sẽ tự bắn thêm thông báo **`Gợi ý chuyển tuyến: Tuyến 32 → Tuyến 21`**.

---

## Luồng 5: Thẻ giao thông, Nạp tiền QR & Lịch sử giao dịch (`TC-05`)

**Màn hình đi qua:** `Trang chủ` → `Thẻ giao thông` → `Nạp tiền QR` → `Lịch sử giao dịch`

1. Về tab **Trang chủ**, bấm ô **`Thẻ giao thông`**.
2. **Kiểm tra màn Thẻ giao thông:**
   - Hiển thị thẻ điện tử **HANOI** nền gradient xanh, tên chủ thẻ, mã thẻ và nhãn **`Đang hoạt động`**.
   - Số dư hiện **`78.000đ`** (đã phản ánh chuyến đi ở Luồng 4).
   - Bấm thử nút làm mới (`↻`) bên cạnh số dư → hiện snackbar *"Đã cập nhật số dư mới nhất"*.
3. Bấm **`Nạp tiền bằng QR`**.
4. **Kiểm tra sinh mã QR động & validation:**
   - Mặc định chọn **`100k`**, mã QR sắc nét hiển thị bên dưới kèm mã giao dịch `GD-...` và nhãn *"Bảo mật an toàn"*.
   - Bấm lần lượt **`50k`**, **`200k`** → quan sát mã QR và mã giao dịch tự động thay đổi theo số tiền.
   - *(Tuỳ chọn)* Xóa ô nhập tay và gõ `5000` → hiện lỗi *"Số tiền nạp tối thiểu là 10.000đ"* và nút xác nhận bị vô hiệu hóa.
   - *(Tuỳ chọn)* Bấm **`Hủy giao dịch`** → quay về màn trước và **số dư không đổi**; sau đó mở lại **`Nạp tiền bằng QR`**.
5. Chọn lại mệnh giá **`100k`** → bấm **`Xác nhận thanh toán (Giả lập)`**.
6. **Kiểm tra kết quả nạp tiền:**
   - Hiện biên lai **"Nạp tiền thành công! +100.000đ · Số dư mới: 178.000đ"**.
   - Bấm **`Hoàn tất`** → quay về **Thẻ giao thông** thấy số dư cập nhật **`178.000đ`**.
7. Bấm **`Lịch sử giao dịch >`**.
8. **Kiểm tra Lịch sử giao dịch:**
   - Đầu danh sách có **`+100.000đ`** (màu xanh lá — *Nạp tiền QR*), phía dưới có **`-7.000đ`** (màu đỏ — *Thanh toán vé xe*) và **`+85.000đ`** (*Khởi tạo thẻ HANOI*).
   - Bấm lọc thử **`Nạp tiền`** và **`Thanh toán vé`** để kiểm tra bộ lọc và 2 ô thống kê **Tổng tiền nạp / Tổng chi tiền vé**.

---

## Luồng 6: Khóa thẻ tạm thời & Chặn giao dịch (`TC-06`)

**Màn hình đi qua:** `Cá nhân` → `Thẻ giao thông` / `Bản đồ` → `Cá nhân`

1. Chọn tab **Cá nhân** trên thanh Bottom Navigation.
2. Quan sát card hồ sơ người dùng (Avatar viết tắt, họ tên, email/SĐT, mã thẻ & số dư `178.000đ`).
3. Tại mục **Quản lý thẻ giao thông**, gạt bật công tắc **`Khóa thẻ tạm thời`**.
4. Trong hộp thoại xác nhận, bấm **`Khóa thẻ`**.
   - Trạng thái dưới công tắc chuyển thành màu đỏ: **`Đang tạm khóa (LOCKED)`**.
5. **Kiểm chứng chặn nạp tiền:**
   - Bấm **`Thẻ giao thông`** ngay trong menu → thẻ chuyển sang tông xám **`Đang tạm khóa`** kèm banner cảnh báo đỏ.
   - Bấm nút **`Nạp tiền bằng QR`** → bị chặn, hiện thông báo **`"Thẻ đang bị khóa"`**.
6. **Kiểm chứng chặn thanh toán vé (tuỳ chọn):**
   - Sang tab **Bản đồ** → bấm **`Bắt đầu hành trình`** → chọn **`Thanh toán thẻ (-7.000đ)`** → bị chặn và hiện thông báo **`"Thẻ đang bị khóa"`**.
7. Quay lại tab **Cá nhân**, gạt tắt công tắc **`Khóa thẻ tạm thời`** → bấm **`Mở khóa`** để khôi phục thẻ về **`ACTIVE`**.

---

## Luồng 7: Thông báo hành trình 3 loại & Giả lập sự cố giao thông (`TC-07`)

**Màn hình đi qua:** `Thông báo` (hoặc `Cá nhân` → `Thông báo`)

1. Chọn tab **Thông báo** trên thanh Bottom Navigation.
2. Quan sát danh sách thông báo đang có (gồm **"Sắp đến điểm xuống!"** nền vàng `#FFF8E1` từ Luồng 4 và thông báo nạp tiền QR từ Luồng 5).
3. Bấm nút đỏ **`Giả lập sự cố`** ở góc trên bên phải màn hình.
   *(Hoặc vào tab **Cá nhân** → mục **Chế độ Demo học phần** → bấm nút **`Kích hoạt`**).*
4. **Kết quả cần kiểm tra:**
   - Xuất hiện ngay thẻ cảnh báo đỏ nhạt đầu danh sách + Local Notification:
     **`Thông báo giao thông`** — *"Tuyến 57 đang chậm 5 phút do mật độ phương tiện cao tại Phạm Hùng."*
5. Bấm vào 1 thông báo chưa đọc (có chấm xanh dương) hoặc bấm **`Đọc tất cả`**.
   - Chấm xanh biến mất, thông báo chuyển xuống nhóm **Trước đó (Đã đọc)**.
   - Quay lại tab **Trang chủ** → kiểm tra badge đỏ trên biểu tượng chuông đã cập nhật về `0` (ẩn đi).

---

## 8. Kiểm tra dữ liệu SQLite trực tiếp (Tuỳ chọn khi giảng viên yêu cầu)

1. Trong Android Studio, mở **View → Tool Windows → App Inspection → Database Inspector**.
2. Chọn process `com.hanoibus.app` → mở database `hanoibus.db`.
3. Các bảng cần mở xem nhanh:
   - `routes` (6 tuyến: `32`, `29`, `21`, `57`, `01`, `34`), `stops`, `route_stops`, `route_polylines`.
   - `users` (mật khẩu đã hash SHA-256 + salt, không phải plain text).
   - `transit_cards` (số dư `178000`, trạng thái `ACTIVE`).
   - `transactions` (đủ bản ghi `INIT`, `TICKET`, `TOP_UP`).
   - `trip_histories` (chuyến `Tuyến 32` vừa hoàn tất).
   - `notifications` (đủ cảnh báo `ARRIVING`, `TRANSFER`, `TRAFFIC`).

---

## 9. Xử lý nhanh các sự cố thường gặp khi Demo

| Tình huống | Cách xử lý nhanh |
| :--- | :--- |
| Bản đồ **trắng không hiện đường phố** | Kiểm tra Emulator/điện thoại có mạng Internet; zoom nhẹ hoặc bấm nút `Re-center`. |
| Không thấy **Local Notification** trên thanh thông báo Android | Chạy lệnh `adb shell pm grant com.hanoibus.app android.permission.POST_NOTIFICATIONS` (lưu ý: Banner nổi màu vàng vẫn luôn hiện trên bản đồ kể cả khi chưa cấp quyền). |
| Muốn **đưa app về trạng thái ban đầu** để demo lại từ đầu | Chạy `.\scripts\prepare_demo.ps1 -SkipBuild`. |
| Gặp lỗi **"Số dư không đủ"** khi thử thanh toán vé | Bấm nút **`Nạp tiền QR ngay`** ngay trong dialog để chuyển thẳng sang màn Nạp tiền QR. |
