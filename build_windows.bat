@echo off
echo ========================================================================
echo   Building Yonko Devil Fruits (Magu Magu + Gura Gura) Forge 1.20.1
echo ========================================================================
where java >nul 2>nul
if %errorlevel% neq 0 (
    echo [ERROR] Chua cai Java 17! Hay cai Eclipse Temurin JDK 17.
    pause
    exit /b 1
)
where gradle >nul 2>nul
if %errorlevel% equ 0 (
    gradle clean build --no-daemon
) else if exist gradlew.bat (
    call gradlew.bat clean build --no-daemon
) else (
    echo [INFO] Hay cai Gradle 8.8 hoac day repo len GitHub de GitHub Actions tu dong build file .jar!
    pause
    exit /b 1
)
echo.
echo [VERIFY] Kiem tra cau truc ben trong file .jar:
for %%f in (build\libs\magu-gura-yonko-mod-*.jar) do jar tf "%%f" | findstr /R "mods.toml mixins.json refmap.json assets/yonkofruits"
echo.
echo [DONE] Lay file .jar thanh pham trong thu muc: build\libs\
pause
