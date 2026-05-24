@echo off
set PATH=%PATH%;C:\w64devkit\bin

echo ================================
echo    SCREENCAST BUILD SYSTEM
echo ================================
echo.

echo [*] Cleaning old build...
if exist mirror.exe del mirror.exe

echo [*] Compiling with FULL static linking...
g++ main.cpp -o mirror.exe ^
    -I"C:\SFML\include" ^
    -L"C:\SFML\lib" ^
    -lsfml-graphics-s ^
    -lsfml-window-s ^
    -lsfml-network-s ^
    -lsfml-system-s ^
    -lfreetype ^
    -lopengl32 ^
    -lwinmm ^
    -lgdi32 ^
    -lws2_32 ^
    -static ^
    -DSFML_STATIC

if exist mirror.exe (
    echo.
    echo [OK] Build successful!
    echo [OK] mirror.exe is fully static
    echo [OK] No DLLs needed at all!
    echo.
    echo Run start_mirror.bat to launch
) else (
    echo.
    echo [!] Build failed!
    echo [!] Trying alternative method...
    echo.

    g++ main.cpp -o mirror.exe ^
        -I"C:\SFML\include" ^
        -L"C:\SFML\lib" ^
        -lsfml-graphics ^
        -lsfml-window ^
        -lsfml-network ^
        -lsfml-system ^
        -lws2_32 ^
        -lopengl32 ^
        -lwinmm ^
        -lgdi32

    if exist mirror.exe (
        echo [OK] Alternative build worked!
        copy "C:\SFML\bin\*.dll" . >nul
        echo [OK] SFML DLLs copied
    ) else (
        echo [!] Both methods failed!
        echo [!] Check SFML installation
    )
)
pause