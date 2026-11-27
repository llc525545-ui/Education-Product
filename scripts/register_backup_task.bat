@echo off
REM Регистрирует ежедневное задание резервного копирования в 23:00 (запускать от имени администратора)
schtasks /Create /TN "3DPrintService_Backup" /TR "\"%~dp0backup_db.bat\"" /SC DAILY /ST 23:00 /RL HIGHEST /F
schtasks /Query /TN "3DPrintService_Backup"
