-- =====================================================================
--  3D Print Service — защита БД: автоматическая блокировка пользователей,
--  роли и разграничение прав доступа.
--  Запуск:  psql -U postgres -d 3dprint -f 02_security.sql
-- =====================================================================

-- ---------- Параметры политики блокировки ----------
--  5 неудачных попыток за 15 минут  -> временная блокировка на 15 минут
-- 20 неудачных попыток за 24 часа   -> постоянная блокировка (снимает администратор)

CREATE OR REPLACE FUNCTION fn_on_login_attempt()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
DECLARE
    v_fail_15m INT;
    v_fail_24h INT;
BEGIN
    IF NEW.success THEN
        -- успешный вход сбрасывает счётчик
        UPDATE users SET failedattempts = 0, lockeduntil = NULL
         WHERE lower(email) = lower(NEW.email);
        RETURN NEW;
    END IF;

    UPDATE users SET failedattempts = failedattempts + 1
     WHERE lower(email) = lower(NEW.email);

    SELECT count(*) INTO v_fail_15m FROM loginattempts
     WHERE lower(email) = lower(NEW.email) AND NOT success
       AND attempttime > now() - INTERVAL '15 minutes';

    SELECT count(*) INTO v_fail_24h FROM loginattempts
     WHERE lower(email) = lower(NEW.email) AND NOT success
       AND attempttime > now() - INTERVAL '24 hours';

    IF v_fail_24h >= 20 THEN
        UPDATE users SET isblocked = TRUE WHERE lower(email) = lower(NEW.email) AND NOT isblocked;
        IF FOUND THEN
            INSERT INTO auditlog (tablename, action, changedby, details)
            VALUES ('Users', 'BLOCK', current_user,
                    'Постоянная блокировка ' || NEW.email || ': ' || v_fail_24h || ' неудачных попыток за 24 ч');
        END IF;
    ELSIF v_fail_15m >= 5 THEN
        UPDATE users SET lockeduntil = now() + INTERVAL '15 minutes'
         WHERE lower(email) = lower(NEW.email)
           AND (lockeduntil IS NULL OR lockeduntil < now());
        IF FOUND THEN
            INSERT INTO auditlog (tablename, action, changedby, details)
            VALUES ('Users', 'LOCK', current_user,
                    'Временная блокировка ' || NEW.email || ' на 15 минут: ' || v_fail_15m || ' неудачных попыток');
        END IF;
    END IF;
    RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_login_attempt ON loginattempts;
CREATE TRIGGER trg_login_attempt
    AFTER INSERT ON loginattempts
    FOR EACH ROW EXECUTE FUNCTION fn_on_login_attempt();

-- Проверка состояния учётной записи перед входом
CREATE OR REPLACE FUNCTION fn_account_state(p_email VARCHAR)
RETURNS TEXT LANGUAGE sql STABLE AS $$
    SELECT CASE
             WHEN u.userid IS NULL                 THEN 'NOT_FOUND'
             WHEN u.isblocked                      THEN 'BLOCKED'
             WHEN u.lockeduntil > now()            THEN 'LOCKED'
             ELSE 'OK'
           END
    FROM (SELECT 1) d
    LEFT JOIN users u ON lower(u.email) = lower(p_email);
$$;

-- Разблокировка администратором
CREATE OR REPLACE PROCEDURE usp_unlockuser(p_userid INT)
LANGUAGE plpgsql AS $$
BEGIN
    UPDATE users SET isblocked = FALSE, lockeduntil = NULL, failedattempts = 0 WHERE userid = p_userid;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Пользователь % не найден.', p_userid;
    END IF;
    INSERT INTO auditlog (tablename, action, changedby, details)
    VALUES ('Users', 'UNLOCK', current_user, 'Разблокирован UserID=' || p_userid);
END $$;

-- ---------- Роли и иерархия ----------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'db_viewer')   THEN CREATE ROLE db_viewer NOLOGIN;   END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'db_operator') THEN CREATE ROLE db_operator NOLOGIN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'db_admin')    THEN CREATE ROLE db_admin NOLOGIN;    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'viewer_login')   THEN CREATE ROLE viewer_login   LOGIN PASSWORD 'Viewer123!';   END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'operator_login') THEN CREATE ROLE operator_login LOGIN PASSWORD 'Operator123!'; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'admin_login')    THEN CREATE ROLE admin_login    LOGIN PASSWORD 'Admin123!';    END IF;
    -- отдельная учётная запись для приложения
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'app_user')       THEN CREATE ROLE app_user       LOGIN PASSWORD 'App3DPrint!';  END IF;
END $$;

GRANT db_viewer   TO db_operator;
GRANT db_operator TO db_admin;
GRANT db_viewer   TO viewer_login;
GRANT db_operator TO operator_login;
GRANT db_admin    TO admin_login;
GRANT db_admin    TO app_user;

DO $$
BEGIN
    EXECUTE format('GRANT CONNECT ON DATABASE %I TO db_viewer', current_database());
END $$;
GRANT USAGE ON SCHEMA public TO db_viewer;

-- журналы и реестр рисков недоступны просмотру и оператору (снимаем права, выданные ранее)
REVOKE ALL ON auditlog, securityrisks, loginattempts FROM db_viewer, db_operator;
REVOKE INSERT, UPDATE, DELETE ON vw_activeprintjobs, vw_usermaterialstock FROM db_viewer, db_operator;
GRANT SELECT ON users, categories, models, printerspecs, userprinters, usermaterials, printjobs TO db_viewer;
GRANT SELECT ON vw_activeprintjobs, vw_usermaterialstock TO db_viewer;

GRANT INSERT, UPDATE ON categories, models, printerspecs, userprinters, usermaterials, printjobs TO db_operator;
GRANT INSERT ON users TO db_operator;
REVOKE UPDATE ON users FROM db_operator;
GRANT UPDATE (fio, phone) ON users TO db_operator;      -- Email меняет только администратор
GRANT INSERT ON auditlog, loginattempts TO db_operator;  -- запись в журналы выполняют триггеры
GRANT USAGE ON ALL SEQUENCES IN SCHEMA public TO db_operator;
GRANT EXECUTE ON FUNCTION fn_startprintjob(INT, INT, INT, INT) TO db_operator;
GRANT EXECUTE ON PROCEDURE usp_startprintjob(INT, INT, INT, INT) TO db_operator;
GRANT EXECUTE ON PROCEDURE usp_updateprinterstatus(INT, VARCHAR) TO db_operator;

GRANT ALL PRIVILEGES ON ALL TABLES    IN SCHEMA public TO db_admin;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO db_admin;
GRANT EXECUTE ON PROCEDURE usp_unlockuser(INT) TO db_admin;

REVOKE ALL ON PROCEDURE usp_unlockuser(INT) FROM PUBLIC;
