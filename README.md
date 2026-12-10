
# Personal Finance Tracker

Personal Finance Tracker là ứng dụng Android hỗ trợ quản lý thu nhập, chi tiêu và ngân sách cá nhân. Ứng dụng giúp người dùng ghi nhận giao dịch, theo dõi tình hình tài chính và xem thống kê chi tiêu theo từng tháng.

Dự án được phát triển bằng Java và XML trên Android Studio, sử dụng Room Database để lưu trữ dữ liệu cục bộ.

## 1. Chức năng chính

### 1.1. Tổng quan tài chính (Dashboard)
- Hiển thị tổng thu nhập, tổng chi tiêu và số dư.
- Theo dõi dữ liệu theo tháng.
- Hiển thị các giao dịch gần đây.
- Truy cập nhanh chức năng thêm và xem giao dịch.

### 1.2. Quản lý giao dịch (Transactions)
- Thêm giao dịch thu nhập hoặc chi tiêu.
- Xem chi tiết giao dịch.
- Chỉnh sửa và xóa giao dịch.
- Lưu số tiền, danh mục, ngày và ghi chú.
- Lọc giao dịch theo Tất cả, Thu nhập và Chi tiêu.
- Xem lịch sử giao dịch theo tháng/năm.

### 1.3. Quản lý danh mục (Categories)
- Thêm, sửa và xóa danh mục.
- Phân loại danh mục Thu nhập hoặc Chi tiêu.
- Lựa chọn biểu tượng danh mục.
- Lọc danh mục theo loại.
- Hỗ trợ sắp xếp danh mục theo tên A–Z.

### 1.4. Quản lý ngân sách (Budget)
- Thiết lập hạn mức ngân sách theo tháng.
- Xem tổng tiền đã chi và số tiền còn lại.
- Theo dõi tỷ lệ sử dụng ngân sách.
- Cảnh báo khi sử dụng từ 80% ngân sách.
- Cảnh báo khi vượt quá hạn mức.
- Chỉnh sửa hoặc xóa ngân sách đã thiết lập.

### 1.5. Thống kê tài chính (Statistics)
- Thống kê tổng thu nhập và chi tiêu theo tháng.
- Hiển thị tỷ lệ chi tiêu so với tổng dòng tiền.
- Phân loại chi tiêu theo danh mục.
- Trực quan hóa dữ liệu bằng biểu đồ.
- Cập nhật số liệu khi giao dịch thay đổi.

### 1.6. Cài đặt (Settings)
- Bật hoặc tắt sắp xếp danh mục theo tên A–Z.

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ | Java |
| Giao diện | XML, Material Components |
| Môi trường | Android Studio |
| Kiến trúc | MVVM, Repository |
| Cơ sở dữ liệu | Room Database (SQLite) |
| Xử lý dữ liệu | LiveData, ViewModel |
| Danh sách | RecyclerView |
| Build | Gradle Kotlin DSL |
| Unit Test | JUnit |
| Android UI Test | Espresso |

## 3. Yêu cầu môi trường

- Android Studio tương thích với cấu hình Gradle của dự án.
- Android SDK API 37 để biên dịch.
- Thiết bị hoặc Android Emulator từ API 26 trở lên.
- Java 11 được cấu hình cho việc biên dịch mã nguồn.
- Gradle JDK tương thích với phiên bản Android Gradle Plugin của dự án.
- Android Gradle Plugin: 9.4.1.

## 4. Hướng dẫn cài đặt và chạy

### Bước 1: Clone repository

```bash
git clone https://github.com/NaG-QuanOwO/PersonalFinanceTracker.git
```

### Bước 2: Mở dự án

1. Khởi động Android Studio.
2. Chọn Open.
3. Chọn thư mục PersonalFinanceTracker vừa clone.
4. Chờ Android Studio hoàn tất Gradle Sync.
5. Cài đặt SDK còn thiếu nếu được yêu cầu.

### Bước 3: Chạy ứng dụng

1. Mở Device Manager.
2. Khởi động Android Emulator hoặc kết nối thiết bị Android.
3. Chọn cấu hình chạy app.
4. Nhấn Run để cài đặt và mở ứng dụng.

## 5. Build ứng dụng

Tại thư mục gốc dự án, chạy trên Windows:

```powershell
.\gradlew.bat :app:assembleDebug --console=plain
```

APK Debug sau khi build:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## 6. Hướng dẫn kiểm thử

### 6.1. Unit Test

```powershell
.\gradlew.bat :app:testDebugUnitTest --console=plain
```

### 6.2. Instrumentation Test

Khởi động Android Emulator trước khi chạy:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --console=plain
```

### 6.3. Kết quả kiểm thử đã ghi nhận

Trong đợt kiểm thử ngày 10/12/2026:

- Build APK: SUCCESSFUL.
- Unit Test: 11/11 PASS.
- Instrumentation Test: 7/7 PASS.
- Kiểm thử thủ công: Thêm, sửa, xóa và lọc giao dịch hoạt động.
- Dashboard, Budget và Statistics hiển thị số liệu nhất quán với giao dịch được thêm.

Kết quả được ghi nhận trên Android Emulator Pixel 10 Pro XL. Kết quả có thể cần kiểm tra lại khi mã nguồn hoặc môi trường thay đổi.

## 7. Cấu trúc mã nguồn

```text
app/src/
├── main/
│   ├── java/com/example/personalfinancetracker/
│   │   ├── data/
│   │   ├── repository/
│   │   └── ui/
│   │       ├── budget/
│   │       ├── category/
│   │       ├── dashboard/
│   │       ├── main/
│   │       ├── settings/
│   │       ├── statistics/
│   │       └── transaction/
│   └── res/
├── test/
└── androidTest/
```

- `data`: Các thành phần cơ sở dữ liệu, DAO và Model.
- `repository`: Tầng truy cập và xử lý dữ liệu.
- `ui`: Giao diện và ViewModel của các chức năng.
- `test`: Unit Test.
- `androidTest`: Các bài kiểm thử trên thiết bị Android.

## 8. Lưu trữ dữ liệu

Ứng dụng sử dụng Room Database với cơ sở dữ liệu `finance_db`.

Các bảng chính:
- `categories`: Danh mục thu nhập, chi tiêu.
- `transactions`: Các giao dịch tài chính.
- `budgets`: Hạn mức ngân sách theo tháng.

## 9. Thông tin dự án

- Tên dự án: Personal Finance Tracker.
- Nền tảng: Android.
- Loại dự án: Đồ án nhóm học phần Phát triển ứng dụng trên thiết bị di động.
- Nhóm phát triển: 5 thành viên.
- Repository: https://github.com/NaG-QuanOwO/PersonalFinanceTracker