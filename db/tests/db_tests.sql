-- Автотесты БД 3D Print Service (выполняются в транзакции и откатываются)
\set ON_ERROR_STOP 1
BEGIN;
DO $$
DECLARE v_uid INT; v_pid INT; v_mid INT; v_model INT; v_job INT; v_left INT; v_state TEXT; v_ok BOOLEAN;
BEGIN
  SELECT userid INTO v_uid FROM users WHERE email='user@3dprint.local';
  SELECT printerid INTO v_pid FROM userprinters WHERE ownerid=v_uid AND printerstatus='Free' LIMIT 1;
  SELECT materialid, remaininggrams INTO v_mid, v_left FROM usermaterials WHERE ownerid=v_uid AND materialtype='PLA';
  SELECT modelid INTO v_model FROM models WHERE modelname='Фигурка дракона';

  -- T1: успешный запуск печати
  v_job := fn_startprintjob(v_uid, v_model, v_pid, v_mid);
  ASSERT v_job IS NOT NULL, 'T1: задание не создано';
  ASSERT (SELECT remaininggrams FROM usermaterials WHERE materialid=v_mid) = v_left - 52, 'T1: пластик не списан';
  ASSERT (SELECT printerstatus FROM userprinters WHERE printerid=v_pid) = 'Printing', 'T1: принтер не занят';
  ASSERT EXISTS (SELECT 1 FROM auditlog WHERE details LIKE 'PrinterID=' || v_pid || ':%Printing'), 'T1: нет записи аудита';
  RAISE NOTICE 'T1 PASS: задание % создано, пластик списан, аудит записан', v_job;

  -- T2: повторный запуск на занятом принтере -> ошибка
  v_ok := FALSE;
  BEGIN PERFORM fn_startprintjob(v_uid, v_model, v_pid, v_mid);
  EXCEPTION WHEN OTHERS THEN v_ok := SQLERRM LIKE 'Принтер занят%'; END;
  ASSERT v_ok, 'T2: занятый принтер не отклонён';
  RAISE NOTICE 'T2 PASS: занятый принтер отклонён';

  -- T3: недостаточно пластика (ABS 150 г, ваза 210 г)
  UPDATE userprinters SET printerstatus='Free' WHERE printerid=v_pid;
  v_ok := FALSE;
  -- ИСПРАВЛЕНО: в данных две модели «Ваза…», подзапрос без LIMIT возвращал 2 строки (ошибка 21000)
  BEGIN PERFORM fn_startprintjob(v_uid, (SELECT modelid FROM models WHERE modelname LIKE 'Ваза%' ORDER BY modelid LIMIT 1), v_pid,
                                 (SELECT materialid FROM usermaterials WHERE ownerid=v_uid AND materialtype='ABS'));
  EXCEPTION WHEN OTHERS THEN v_ok := SQLERRM LIKE 'Недостаточно пластика%'; END;
  ASSERT v_ok, 'T3: нехватка пластика не обнаружена';
  RAISE NOTICE 'T3 PASS: нехватка пластика обнаружена';

  -- T4: модель на модерации печатать нельзя
  -- ИСПРАВЛЕНО: тест зависел от наличия Pending-модели в данных; теперь она создаётся внутри транзакции
  IF NOT EXISTS (SELECT 1 FROM models WHERE moderationstatus = 'Pending') THEN
    INSERT INTO models (modelname, volumecm3, weightgrams, categoryid, authorid, moderationstatus)
    VALUES ('Тестовая модель на модерации', 10, 10, (SELECT min(categoryid) FROM categories), v_uid, 'Pending');
  END IF;
  v_ok := FALSE;
  BEGIN PERFORM fn_startprintjob(v_uid, (SELECT modelid FROM models WHERE moderationstatus='Pending' LIMIT 1), v_pid, v_mid);
  EXCEPTION WHEN OTHERS THEN v_ok := SQLERRM LIKE '%модерацию%'; END;
  ASSERT v_ok, 'T4: модель на модерации не отклонена';
  RAISE NOTICE 'T4 PASS: модель на модерации отклонена';

  -- T5: завершение задания проставляет EndTime и 100%%
  UPDATE printjobs SET jobstatus='Completed' WHERE jobid=v_job;
  ASSERT (SELECT endtime IS NOT NULL AND progress=100 FROM printjobs WHERE jobid=v_job), 'T5: EndTime не заполнен';
  RAISE NOTICE 'T5 PASS: EndTime и прогресс 100%% установлены триггером';

  -- T6: CHECK-ограничения
  v_ok := FALSE;
  BEGIN UPDATE printjobs SET progress=150 WHERE jobid=v_job; EXCEPTION WHEN check_violation THEN v_ok := TRUE; END;
  ASSERT v_ok, 'T6: прогресс 150 принят';
  RAISE NOTICE 'T6 PASS: CHECK progress 0..100 работает';

  -- T7: автоблокировка после 5 неудачных попыток
  -- ИСПРАВЛЕНО: тест использовал реальную учётную запись petrova@3dprint.local, которая уже была
  -- заблокирована администратором (BLOCKED); теперь отдельный тестовый пользователь создаётся внутри транзакции
  INSERT INTO users (fio, email, phone, passwordhash) VALUES ('Тест Блокировки', 'locktest@3dprint.local', '+70000000000', 'x')
  ON CONFLICT (email) DO NOTHING;
  INSERT INTO loginattempts(email, success) SELECT 'locktest@3dprint.local', FALSE FROM generate_series(1,4);
  ASSERT fn_account_state('locktest@3dprint.local') = 'OK', 'T7: блокировка раньше времени';
  INSERT INTO loginattempts(email, success) VALUES ('locktest@3dprint.local', FALSE);
  ASSERT fn_account_state('locktest@3dprint.local') = 'LOCKED', 'T7: нет блокировки после 5 попыток';
  ASSERT EXISTS (SELECT 1 FROM auditlog WHERE action='LOCK'), 'T7: нет записи LOCK в аудите';
  RAISE NOTICE 'T7 PASS: после 5 неудачных попыток учётная запись заблокирована';

  -- T8: постоянная блокировка после 20 попыток и разблокировка администратором
  INSERT INTO loginattempts(email, success) SELECT 'locktest@3dprint.local', FALSE FROM generate_series(1,15);
  ASSERT fn_account_state('locktest@3dprint.local') = 'BLOCKED', 'T8: нет постоянной блокировки';
  SELECT userid INTO v_uid FROM users WHERE email='locktest@3dprint.local';
  CALL usp_unlockuser(v_uid);
  ASSERT fn_account_state('locktest@3dprint.local') = 'OK', 'T8: разблокировка не сработала';
  RAISE NOTICE 'T8 PASS: постоянная блокировка и разблокировка работают';

  -- T9: SQL-инъекция в параметре не срабатывает (параметр — данные, а не код)
  ASSERT fn_account_state($i$' OR '1'='1$i$) = 'NOT_FOUND', 'T9: инъекция сработала';
  RAISE NOTICE 'T9 PASS: строка-инъекция обработана как обычные данные';
END $$;
ROLLBACK;
