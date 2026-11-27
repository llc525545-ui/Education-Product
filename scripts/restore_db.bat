@echo off
REM Восстановление БД из резервной копии: restore_db.bat C:\Backup\3dprint\3dprint_2026-12-01_23-00.backup
set PGBIN=C:\Program Files\PostgreSQL\17\bin
if "%~1"=="" (echo Укажите файл резервной копии & exit /b 1)
"%PGBIN%\pg_restore.exe" -h localhost -U postgres -d 3dprint --clean --if-exists "%~1"
