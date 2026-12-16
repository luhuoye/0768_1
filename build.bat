@echo off
setlocal
py -3.11 -m pip install --upgrade pip
py -3.11 -m pip install -r requirements.txt pyinstaller
py -3.11 -m PyInstaller --noconfirm --clean --onefile --windowed --name shytbburma --version-file version_info.txt --paths src\canvas src\main\python\main.py
if errorlevel 1 exit /b 1
echo Build complete: dist\shytbburma.exe
pause
