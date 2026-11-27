@echo off
REM ================================================================
REM  3D Print Service - резервное копирование БД PostgreSQL
REM  Запускается вручную или Планировщиком заданий Windows
REM  (ежедневно в 23:00, см. register_backup_task.bat)
REM ================================================================
chcp 65001 > nul
set PGBIN=C:\Program Files\PostgreSQL\17\bin
set PGHOST=localhost
set PGPORT=5432
set PGUSER=postgres
REM пароль берётся из %APPDATA%\postgresql\pgpass.conf (не хранится в скрипте)
set DBNAME=3dprint
set BACKUP_DIR=C:\Backup\3dprint
set KEEP_DAYS=14

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm"') do set STAMP=%%i

echo [%date% %time%] Начало резервного копирования %DBNAME% >> "%BACKUP_DIR%\backup.log"
"%PGBIN%\pg_dump.exe" -h %PGHOST% -p %PGPORT% -U %PGUSER% -F c -b -f "%BACKUP_DIR%\%DBNAME%_%STAMP%.backup" %DBNAME%
if errorlevel 1 (
    echo [%date% %time%] ОШИБКА pg_dump >> "%BACKUP_DIR%\backup.log"
    exit /b 1
)
"%PGBIN%\pg_dumpall.exe" -h %PGHOST% -p %PGPORT% -U %PGUSER% --globals-only -f "%BACKUP_DIR%\roles_%STAMP%.sql"

REM удаляем копии старше KEEP_DAYS дней
forfiles /p "%BACKUP_DIR%" /m *.backup /d -%KEEP_DAYS% /c "cmd /c del @path" 2>nul
forfiles /p "%BACKUP_DIR%" /m roles_*.sql /d -%KEEP_DAYS% /c "cmd /c del @path" 2>nul
echo [%date% %time%] Успешно: %DBNAME%_%STAMP%.backup >> "%BACKUP_DIR%\backup.log"
