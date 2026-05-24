@echo off
echo [*] Downloading missing compiler pieces...

:: Downloads libstdc++-6.dll
powershell -Command "Invoke-WebRequest -Uri 'https://github.com/skeeto/w64devkit/releases/download/v2.0.0/w64devkit-2.0.0.zip' -OutFile 'temp.zip'"

echo [*] Extracting files...
powershell -Command "Expand-Archive -Path 'temp.zip' -DestinationPath 'temp_folder' -Force"

echo [*] Moving DLLs to ScreenMirror...
copy "temp_folder\w64devkit\bin\libstdc++-6.dll" .
copy "temp_folder\w64devkit\bin\libgcc_s_seh-1.dll" .
copy "temp_folder\w64devkit\bin\libwinpthread-1.dll" .

echo [*] Cleaning up...
del temp.zip
rd /s /q temp_folder

echo [!] DONE! Check your folder for the DLLs now.
pause