@echo off
chcp 65001 >nul
echo === Toi uu chong miss thong bao cho Xiaomi (HYPEROS1) ===
adb devices

echo 1. Miễn trừ Doze & Tối ưu pin (DeviceIdle Whitelist)
adb shell dumpsys deviceidle whitelist +com.zing.zalo
adb shell dumpsys deviceidle whitelist +com.facebook.orca
adb shell dumpsys deviceidle whitelist +org.telegram.messenger
adb shell dumpsys deviceidle whitelist +com.google.android.gm
adb shell dumpsys deviceidle whitelist +com.google.android.gms
adb shell dumpsys deviceidle whitelist +vn.xiaomi.hypernotif

echo 2. Mở khóa quyền chạy nền (AppOps & Standby Bucket)
adb shell cmd appops set com.zing.zalo RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set com.facebook.orca RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set org.telegram.messenger RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set com.google.android.gm RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set com.google.android.gms RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set vn.xiaomi.hypernotif RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set com.zing.zalo RUN_IN_BACKGROUND allow
adb shell cmd appops set com.facebook.orca RUN_IN_BACKGROUND allow
adb shell cmd appops set org.telegram.messenger RUN_IN_BACKGROUND allow
adb shell cmd appops set com.google.android.gm RUN_IN_BACKGROUND allow
adb shell cmd appops set com.google.android.gms RUN_IN_BACKGROUND allow
adb shell cmd appops set vn.xiaomi.hypernotif RUN_IN_BACKGROUND allow
adb shell am set-standby-bucket com.zing.zalo active
adb shell am set-standby-bucket com.facebook.orca active
adb shell am set-standby-bucket org.telegram.messenger active
adb shell am set-standby-bucket com.google.android.gm active
adb shell am set-standby-bucket com.google.android.gms active
adb shell am set-standby-bucket vn.xiaomi.hypernotif active

echo 3. Giữ kết nối Wi-Fi & 4G/5G khi khóa màn hình
adb shell settings put global wifi_sleep_policy 2
adb shell settings put system screen_off_timeout 60000
adb shell settings put global mobile_data_always_on 1

echo 4. Vô hiệu hóa Xiaomi Powerkeeper (Trình diệt app ngầm)
adb shell pm disable-user --user 0 com.miui.powerkeeper
echo.
echo Hoan tat! Hay khoi dong lai may hoac mo ung dung de kiem tra.
pause