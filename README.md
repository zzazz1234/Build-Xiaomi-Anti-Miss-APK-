# HyperNotif Guard — Chống Miss Thông Báo Xiaomi Nội Địa (HYPEROS1)

## Cách 1: Build thành file .apk tự động trên GitHub (Không cần cài Android Studio)
1. Tạo 1 repository mới trên GitHub (Public hoặc Private đều được).
2. Tải toàn bộ thư mục dự án này lên repository đó.
3. Vào tab **Actions** -> chọn **Build Xiaomi Anti-Miss APK** -> bấm **Run workflow**.
4. Chờ khoảng 2 phút, tải file **HyperNotif-Xiaomi-APK.zip** ở mục Artifacts, giải nén ra lấy file `.apk` và cài lên điện thoại Xiaomi.

## Cách 2: Build trực tiếp trên máy tính bằng Android Studio
1. Mở **Android Studio** -> **Open** -> chọn thư mục dự án này.
2. Chờ Gradle Sync hoàn tất.
3. Chọn **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.

## Cách 3: Tối ưu tức thì qua ADB (Windows/macOS/Linux)
1. Bật **Tùy chọn nhà phát triển** -> bật **Gỡ lỗi USB (USB Debugging)** và **Gỡ lỗi USB (Cài đặt bảo mật)** trên Xiaomi.
2. Cắm cáp vào máy tính, chạy file `adb_fix_xiaomi.bat` (Windows) hoặc `bash adb_fix_xiaomi.sh` (macOS/Linux).
