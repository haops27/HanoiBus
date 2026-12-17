# GEMINI.md — Hướng dẫn cho AI Agent (Dự án HanoiBus)

File này là quy chuẩn làm việc và nguồn ngữ cảnh kỹ thuật dành cho AI Agent khi thiết kế, lập trình, kiểm thử và bảo trì dự án **HanoiBus**.

---

## 1. Tổng quan dự án & Tài liệu nguồn (Source of Truth)

- **Tên dự án:** **HanoiBus** — *Di chuyển thông minh, kết nối mọi hành trình*
- **Loại dự án:** Ứng dụng di động Android MVP (sản phẩm kết thúc học phần, phát triển cá nhân — Solo Developer).
- **Nguyên tắc cốt lõi:** **Offline-first & Tự chủ khi demo**. Ứng dụng chạy hoàn toàn cục bộ trên thiết bị bằng SQLite và chế độ mô phỏng (Demo Mode), **không** dựng Backend Server, **không** phụ thuộc API bản đồ/GPS trả phí và **không** tích hợp cổng thanh toán tiền thật.

### Tài liệu tham chiếu bắt buộc
Trước khi thiết kế hoặc triển khai tính năng, agent **phải** đối chiếu đúng tài liệu nguồn:
1. **`Plan/PRD.md`**: Đặc tả đầy đủ yêu cầu chức năng (`FR-01` → `FR-08`), danh sách 11 màn hình (`SCR-01` → `SCR-11`), sơ đồ ERD, quy tắc nghiệp vụ, 7 kịch bản nghiệm thu (`TC-01` → `TC-07`) và kịch bản demo 3 phút.
2. **`UI design/Brief image.jpg`**: Mẫu thiết kế UI/UX gốc (Phụ lục 1 – Phụ lục 9). Mọi màn hình phải bám sát bố cục, màu sắc và cấu trúc trực quan từ ảnh này.
3. **`Plan/`**: Thư mục lưu `PRD.md` và toàn bộ kế hoạch theo từng giai đoạn (ví dụ: `Plan/PLAN_PHASE_1.md`). Lưu ý: `Plan/` nằm trong `.gitignore` (chỉ lưu local).
   - **Quy ước bắt buộc:** Mọi file kế hoạch mới (`PLAN_PHASE_2.md`, `PLAN_PHASE_3.md`, `PLAN_PHASE_4.md`, ...) đều phải đặt trong thư mục `Plan/`.

### Ngoài phạm vi MVP (Out-of-Scope — Không tự ý thêm)
- GPS thời gian thực từ đơn vị vận hành (Transerco), cổng thanh toán thật (VNPay/MoMo/VietQR ngân hàng), NFC đọc thẻ vật lý.
- Nhập toàn bộ >130 tuyến buýt Hà Nội, vé tháng điện tử, liên kết Metro/xe công nghệ, đánh giá tài xế, đa ngôn ngữ.

---

## 2. Tech Stack & Kiến trúc chuẩn

| Thành phần | Lựa chọn chuẩn | Ghi chú |
| :--- | :--- | :--- |
| **Ngôn ngữ & SDK** | Kotlin, Android Gradle Kotlin DSL (`build.gradle.kts`) | `minSdk 26`, `targetSdk 34/35` |
| **UI** | Jetpack Compose (Material 3) + Navigation Compose | Mặc định ưu tiên Compose; chỉ dùng XML/ViewBinding nếu người dùng yêu cầu rõ. |
| **Kiến trúc** | MVVM + Repository Pattern | Tách bạch `ui` → `domain` → `data/repository` → `data/local`. |
| **Database** | SQLite qua **Room** | Sinh file `.db` SQLite thật, kiểm tra được qua Android Studio Database Inspector. Chỉ dùng `SQLiteOpenHelper` nếu người dùng yêu cầu thuần SQLite. |
| **Bản đồ** | `osmdroid` (`org.osmdroid:osmdroid-android`) | Dùng OpenStreetMap miễn phí, không cần API Key. |
| **Mã QR** | ZXing Core (`com.google.zxing:core`) | Sinh `Bitmap` mã QR hoàn toàn offline. |
| **JSON & Async** | Gson hoặc Kotlinx Serialization; Coroutines + `StateFlow` | Đọc `assets/seed_data.json`, xử lý DB và timer mô phỏng ngoài Main Thread. |

### Cấu trúc thư mục mục tiêu (`com.hanoibus.app`)
```text
HanoiBus/
├── .gitignore                      # Ignore build artifacts, .idea/, Plan/
├── GEMINI.md                       # File hướng dẫn agent này
├── Plan/                           # Tài liệu & kế hoạch các giai đoạn (ignored trong Git)
│   ├── PRD.md                      # Đặc tả sản phẩm chi tiết
│   └── PLAN_PHASE_1..4.md          # Kế hoạch các giai đoạn
├── UI design/
│   └── Brief image.jpg             # Ảnh giao diện & luồng gốc (Phụ lục 1–9)
└── app/src/main/
    ├── assets/
    │   └── seed_data.json          # Dữ liệu tĩnh 6 tuyến Hà Nội + tài khoản & thông báo mẫu
    └── java/com/hanoibus/app/
        ├── data/
        │   ├── local/
        │   │   ├── entity/         # Các Entity SQLite/Room theo ERD
        │   │   ├── dao/            # Các DAO truy vấn SQL
        │   │   ├── HanoiBusDatabase.kt
        │   │   └── DatabaseSeeder.kt
        │   └── repository/         # AuthRepo, RouteRepo, CardRepo, TripRepo, NotifRepo
        ├── domain/
        │   └── RouteFinder.kt      # Thuật toán tìm tuyến đi thẳng & chuyển 1 tuyến
        ├── ui/
        │   ├── theme/              # Color, Typography, Shape theo Brief
        │   ├── navigation/         # Bottom Nav 4 tab & NavGraph 11 màn hình
        │   ├── auth/               # SCR-01 Splash, Đăng nhập / Đăng ký
        │   ├── home/               # SCR-02 Trang chủ
        │   ├── search/             # SCR-03 Tra cứu tuyến xe
        │   ├── map/                # SCR-04 Bản đồ, SCR-05 Chi tiết trạm & Demo Mode
        │   ├── notification/       # SCR-06 Thông báo hành trình
        │   ├── card/               # SCR-07 Thẻ, SCR-08 Nạp tiền QR, SCR-09 Lịch sử GD
        │   └── profile/            # SCR-10 Lịch sử hành trình, SCR-11 Cá nhân & Quản lý thẻ
        └── MainActivity.kt
```

---

## 3. Quy chuẩn UI/UX & Bản đồ màn hình

### Design Tokens (bám sát `UI design/Brief image.jpg`)
- **Primary Blue:** `#1565C0`
- **Accent Blue:** `#1E88E5`
- **Light Surface / Tint:** `#E3F2FD`
- **Background:** `#F5F7FA`
- **Warning Surface (Sắp đến điểm xuống):** `#FFF8E1`
- **Danger / Traffic Alert:** `#D32F2F`
- **Success:** `#2E7D32`
- **Bo góc (Corner Radius):** Thẻ bo góc mềm `12dp–16dp`, phong cách sáng và sạch.

### Quy chuẩn hiển thị tiếng Việt
- Toàn bộ text giao diện, validation và thông báo lỗi dùng **tiếng Việt tự nhiên**.
- Định dạng chuẩn: tiền tệ `85.000đ` / `7.000đ` / `+100.000đ` / `-7.000đ`, thời gian `~18 phút`, quãng đường `7.0 km`.
- Mọi màn hình danh sách/truy vấn đều phải có đầy đủ trạng thái **Loading**, **Empty State** và **Error State**.

### Điều hướng & 11 màn hình
- **Bottom Navigation Bar (4 tab):** `Trang chủ`, `Bản đồ`, `Thông báo`, `Cá nhân`.
- **11 màn hình:** `SCR-01` (Splash & Auth), `SCR-02` (Home), `SCR-03` (Tra cứu tuyến), `SCR-04` (Bản đồ hành trình), `SCR-05` (Chi tiết tuyến & trạm), `SCR-06` (Thông báo), `SCR-07` (Thẻ giao thông), `SCR-08` (Nạp tiền QR), `SCR-09` (Lịch sử giao dịch), `SCR-10` (Lịch sử hành trình), `SCR-11` (Cá nhân & Quản lý thẻ).
- Khi làm 4 màn hình phụ chưa có mockup chi tiết trong `UI design/Brief image.jpg` (`SCR-05`, `SCR-09`, `SCR-10`, `SCR-11`), giữ đồng bộ hoàn toàn với ngôn ngữ thiết kế của 7 màn hình còn lại.

---

## 4. Quy tắc nghiệp vụ & Toàn vẹn dữ liệu (Bắt buộc tuân thủ)

### 4.1. Tài khoản & Thẻ giao thông
- **Đăng ký (`FR-01`):** Email/SĐT không được trùng lặp; mật khẩu tối thiểu `6` ký tự; mật khẩu lưu dạng **hash** (SHA-256 + salt hoặc tương đương), không lưu plain text.
- **Khởi tạo thẻ tự động:** Đăng ký tài khoản mới thành công **bắt buộc** tự động tạo `01` thẻ HANOI trạng thái `ACTIVE`, số dư mặc định `85.000đ` và `01` giao dịch khởi tạo mẫu.
- **Tài khoản demo trong `seed_data.json`:** `demo@hanoibus.vn`, thẻ HANOI trạng thái `ACTIVE`, số dư `85.000đ`, kèm `3` thông báo mẫu.
- **Toàn vẹn số dư & trạng thái thẻ (`FR-06`, `FR-07`):**
  - Số dư thẻ **không bao giờ `< 0đ`**.
  - Khi thẻ ở trạng thái `LOCKED`: chặn hoàn toàn thao tác thanh toán vé và nạp tiền, hiển thị thông báo *"Thẻ đang bị khóa"*.
  - Mọi thao tác **Nạp tiền (`TOP_UP`)** hoặc **Trừ tiền vé** phải cập nhật `transit_cards.balance_vnd` và chèn bản ghi vào `transactions` trong **cùng 1 SQLite `@Transaction`** (atomic).
- **Nạp tiền QR (`FR-07`):**
  - Mệnh giá chọn nhanh: `50k`, `100k`, `200k` (cho phép nhập tay).
  - Hợp lệ: tối thiểu `10.000đ`, tối đa `5.000.000đ`, là bội số của `1.000đ`.
  - Khi số tiền thay đổi, phải sinh lại mã QR ngay lập tức. Hỗ trợ 2 nút demo: **"Xác nhận thanh toán (Giả lập)"** và **"Hủy giao dịch"**.

### 4.2. Cơ sở dữ liệu & Bộ dữ liệu tĩnh 6 tuyến Hà Nội
- **Schema SQLite:** Gồm 8 bảng thực thể cốt lõi theo ERD trong `Plan/PRD.md` (`users`, `routes`, `stops`, `route_stops`, `transit_cards`, `transactions`, `trip_histories`, `notifications`) và bảng/cấu trúc `route_polylines` (lưu tọa độ đường vẽ theo `route_id + direction_id`).
- **6 tuyến bắt buộc trong `seed_data.json`:**
  - `Tuyến 32`: Nhổn ↔ Giáp Bát (qua Mỹ Đình, Cầu Giấy, Kim Mã, Lê Duẩn) — `7.000đ`
  - `Tuyến 29`: Bến xe Giáp Bát ↔ Tân Lập (qua Mỹ Đình, Nhổn) — `7.000đ`
  - `Tuyến 21`: Bến xe Giáp Bát ↔ Bến xe Yên Nghĩa — `7.000đ`
  - `Tuyến 57`: Nam Thăng Long ↔ KCN Phú Nghĩa (qua Mỹ Đình) — `7.000đ`
  - `Tuyến 01`: Bến xe Gia Lâm ↔ Bến xe Yên Nghĩa (qua Hồ Gươm, Ga Hà Nội) — `7.000đ`
  - `Tuyến 34`: Bến xe Mỹ Đình ↔ Trung tâm Hành chính Gia Lâm (qua Cầu Giấy, Kim Mã) — `7.000đ`
- **Bất biến dữ liệu địa lý:**
  - Mỗi tuyến có `8–12` trạm chính, tách đủ 2 chiều (`direction_id = 0` và `1`), có polyline bám đường phố.
  - **Dùng chung `stop_id` tại điểm trung chuyển:** Các trạm giao nhau (`Mỹ Đình`, `Cầu Giấy`, `Giáp Bát`, `Ga Hà Nội`, `Yên Nghĩa`) **phải trỏ tới cùng một `stop_id`** trong bảng `stops` để thuật toán chuyển tuyến tìm ra kết quả.
  - **Kiểm tra tọa độ Hà Nội:** Luôn có `lat ≈ 21.0x`, `lng ≈ 105.8x` — tuyệt đối không đảo nhầm `lat` và `lng`.

### 4.3. Thuật toán tìm tuyến (`RouteFinder.kt`)
- Autocomplete trạm phải tìm được **không phân biệt hoa/thường** và hỗ trợ **có dấu / không dấu tiếng Việt**.
- Không cho tìm kiếm khi trống 1 trong 2 ô hoặc Điểm đi trùng Điểm đến.
- **Thứ tự ưu tiên:**
  1. **Đi thẳng:** Cùng `route_id` và `direction_id` với `stop_sequence(A) < stop_sequence(B)`.
  2. **Chuyển tối đa 1 tuyến:** Cặp `(Tuyến 1, Tuyến 2)` có chung `stop_id` trung chuyển `T` (hoặc khoảng cách 2 trạm `≤ 300m`) thỏa mãn `A → T` trên Tuyến 1 và `T → B` trên Tuyến 2.
- **Sắp xếp:** Ít chặng chuyển nhất → thời gian ước tính ngắn nhất.
- **Dữ liệu kiểm chứng bắt buộc:**
  - `Nhổn → Mỹ Đình`: trả về tối thiểu `Tuyến 32 (~18 phút · 7.000đ)` và `Tuyến 29 (~22 phút · 7.000đ)`.
  - Đảo chiều `Mỹ Đình → Nhổn`: trả về đúng chiều ngược lại.
  - `Nhổn → Yên Nghĩa`: trả về gợi ý chuyển 1 tuyến `Tuyến 32 → Tuyến 21`.

### 4.4. Bản đồ, Mô phỏng (Demo Mode) & 3 loại thông báo
- Vẽ polyline xanh dương bám đường, marker điểm đi (xanh lá), marker điểm đến (đỏ), các trạm dừng dọc tuyến, icon xe buýt di chuyển và nút re-center.
- Khi bấm **Bắt đầu hành trình**: cho phép chọn thanh toán bằng Thẻ giao thông (kiểm tra `ACTIVE` và `balance >= fare`; thiếu tiền gợi ý chuyển sang `SCR-08`) hoặc bỏ qua thanh toán.
- Xe mô phỏng tự động chạy `3–5 giây / trạm`, có nút Tạm dừng / Kết thúc sớm; khi đến trạm cuối tự động lưu vào `trip_histories`.
- Đủ **3 loại thông báo** (`FR-05`), tự động lưu vào bảng `notifications`:
  1. **Sắp đến điểm xuống** (nền vàng nhạt `#FFF8E1`, icon xe buýt): tự động bắn khi còn `1` trạm cuối (*"Sắp đến điểm xuống! Còn 1 trạm nữa (≈ 2 phút)"*).
  2. **Gợi ý chuyển tuyến** (icon 2 mũi tên đảo chiều): tự động bắn khi đi lộ trình 2 chặng và sắp tới trạm trung chuyển (*"Gợi ý chuyển tuyến: Tuyến 32 → Tuyến 21 · Cách 1 trạm"*).
  3. **Thông báo giao thông** (icon tam giác cảnh báo đỏ): hiển thị chậm chuyến (*"Tuyến 57 đang chậm 5 phút"*) và có nút **"Giả lập cảnh báo giao thông"** trong `SCR-11` hoặc góc `SCR-06` để demo ngay tại chỗ.

---

## 5. Cạm bẫy kỹ thuật cần tránh (Android / Room / osmdroid)

1. **Bản đồ `osmdroid` trắng xóa không tải tile:** Bắt buộc set `Configuration.getInstance().userAgentValue = context.packageName` trước khi khởi tạo `MapView`, và khai báo quyền `INTERNET`, `ACCESS_NETWORK_STATE` trong `AndroidManifest.xml`.
2. **Crash khi truy cập SQLite trên Main Thread:** Toàn bộ DAO phải dùng `suspend fun` hoặc trả về `Flow`, gọi qua `viewModelScope` / `Dispatchers.IO`.
3. **Thông báo không hiện trên Android 13+ (API 33+):** Khai báo quyền `POST_NOTIFICATIONS` trong Manifest, xin quyền runtime trước khi bắn Local Notification và đăng ký `NotificationChannel` đầy đủ.
4. **Auto-seed ghi đè dữ liệu người dùng:** `DatabaseSeeder.kt` phải kiểm tra idempotent (chỉ nạp từ `assets/seed_data.json` khi bảng `routes` đang rỗng) và chạy trong transaction bất đồng bộ.
5. **Lifecycle `MapView` trong Compose (`AndroidView`):** Phải gọi đúng `mapView.onResume()` / `mapView.onPause()` theo `LifecycleEventObserver` để tránh rò rỉ bộ nhớ hoặc đơ tile khi chuyển tab.

---

## 6. Quy trình làm việc & Kiểm chứng của Agent

### Quy tắc thực thi
1. **Đọc trước khi sửa:** Luôn kiểm tra `Plan/PRD.md`, file kế hoạch giai đoạn hiện tại trong `Plan/`, và code hiện có trước khi thay đổi.
2. **Làm gọn theo từng giai đoạn:** Triển khai đúng phạm vi của giai đoạn đang thực hiện (Giai đoạn 1 → 4), tuân thủ Exit Criteria của giai đoạn hiện tại trước khi mở rộng sang giai đoạn sau.
3. **Quy ước đặt tên:**
   - Code (package, class, function, biến, tài nguyên kỹ thuật): **Tiếng Anh** chuẩn Kotlin/Android conventions.
   - Tài liệu, kế hoạch trong `Plan/`, giao diện người dùng và phản hồi trao đổi với người dùng: **Tiếng Việt**.
4. **Cập nhật kế hoạch:** Khi hoàn thành các đầu việc thuộc checklist trong `Plan/PLAN_PHASE_*.md`, cập nhật trạng thái `[x]` tương ứng nếu người dùng đang chạy theo plan đó.

### Lệnh build & kiểm thử (Windows PowerShell)
Khi project Android (Gradle Wrapper) đã được khởi tạo tại thư mục gốc `D:\HanoiBus`, sau mỗi thay đổi code đáng kể, agent **bắt buộc** chạy kiểm chứng trước khi kết luận hoàn thành:

```powershell
# Chạy Unit Test (đặc biệt là RouteFinder, Card/Transaction logic, Validator)
.\gradlew.bat testDebugUnitTest

# Kiểm tra biên dịch toàn bộ ứng dụng (Compose, Room KSP/kapt, resources)
.\gradlew.bat assembleDebug
```

> Lưu ý môi trường: Shell mặc định là **Windows PowerShell 5.1** — không dùng `&&` / `||` theo cú pháp bash; dùng `;` và kiểm tra `$LASTEXITCODE`.

### Danh sách nghiệm thu cuối cùng (Definition of Done)
Mọi thay đổi liên quan đến tính năng cần đảm bảo không làm vỡ 7 Test Cases cốt lõi trong `Plan/PRD.md`:
- `TC-01`: Đăng ký mới → tự tạo thẻ `ACTIVE` số dư `85.000đ`.
- `TC-02`: Tra cứu `Nhổn → Mỹ Đình` (`Tuyến 32`, `29`) và đảo chiều `⇅`.
- `TC-03`: Tra cứu `Nhổn → Yên Nghĩa` → gợi ý chuyển 1 tuyến (`Tuyến 32 → Tuyến 21`).
- `TC-04`: Chạy Demo Mode `Tuyến 32` có trừ vé `7.000đ` → bắn thông báo còn 1 trạm → lưu Lịch sử hành trình.
- `TC-05`: Nạp tiền QR `100k` + xác nhận giả lập → cộng đúng `100.000đ` + ghi Lịch sử giao dịch.
- `TC-06`: Khóa thẻ → chặn thanh toán vé & nạp tiền (*"Thẻ đang bị khóa"*).
- `TC-07`: Bấm giả lập sự cố giao thông → hiện *"Tuyến 57 đang chậm 5 phút"* trong Thông báo.
