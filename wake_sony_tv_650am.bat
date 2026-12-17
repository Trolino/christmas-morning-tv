@echo off
REM ============================================================
REM Sony 55" Android TV 6:50 AM Mon-Fri Wake & Launch Script
REM 1. Replace TV_IP with your Sony TV's local IP (Settings > Network)
REM 2. Schedule in Windows Task Scheduler for 6:50 AM Mon-Fri
REM ============================================================
set TV_IP=192.168.1.XXX

adb connect %TV_IP%:5555
timeout /t 2 /nobreak >nul
adb -s %TV_IP%:5555 shell input keyevent KEYCODE_WAKEUP
timeout /t 3 /nobreak >nul
adb -s %TV_IP%:5555 shell am start -n com.javier.christmastv/.MainActivity
