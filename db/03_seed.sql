-- =====================================================================
--  3D Print Service — начальные (демонстрационные) данные.
--  Повторный запуск не создаёт дубликатов.
--  Учётные записи приложения:
--     admin@3dprint.local / admin123   (роль Admin)
--     user@3dprint.local  / user123    (роль User)
-- =====================================================================

INSERT INTO users (fio, email, phone, passwordhash, role)
SELECT 'Администратор системы', 'admin@3dprint.local', '89000000001', crypt('admin123', gen_salt('bf', 10)), 'Admin'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@3dprint.local');

INSERT INTO users (fio, email, phone, passwordhash, role)
SELECT 'Иванов Иван Иванович', 'user@3dprint.local', '89001112233', crypt('user123', gen_salt('bf', 10)), 'User'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'user@3dprint.local');

INSERT INTO users (fio, email, phone, passwordhash, role)
SELECT 'Петрова Анна Сергеевна', 'petrova@3dprint.local', '89004445566', crypt('user123', gen_salt('bf', 10)), 'User'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'petrova@3dprint.local');

INSERT INTO categories (categoryname)
SELECT c FROM unnest(ARRAY['Фигурки', 'Запчасти', 'Декор', 'Игрушки', 'Инструменты', 'Архитектура']) AS c
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE categoryname = c);

INSERT INTO printerspecs (brand, modelname, printspeedmax)
SELECT b, m, s FROM (VALUES ('Creality', 'Ender 3 V3', 250),
                            ('Bambu Lab', 'P1S', 500),
                            ('Prusa', 'MK4', 200),
                            ('Anycubic', 'Kobra 2', 300)) v(b, m, s)
WHERE NOT EXISTS (SELECT 1 FROM printerspecs p WHERE p.brand = v.b AND p.modelname = v.m);

INSERT INTO models (modelname, volumecm3, weightgrams, categoryid, authorid, moderationstatus)
SELECT v.n, v.vol, v.w, c.categoryid, u.userid, v.st
FROM (VALUES ('Фигурка дракона',        45,  52, 'Фигурки',     'Approved'),
             ('Шестерня редуктора',     12,  15, 'Запчасти',    'Approved'),
             ('Ваза «Спираль»',        180, 210, 'Декор',       'Approved'),
             ('Подставка для телефона', 70,  85, 'Инструменты', 'Approved'),
             ('Макет башни',           320, 380, 'Архитектура', 'Pending')) v(n, vol, w, cat, st)
JOIN categories c ON c.categoryname = v.cat
JOIN users u ON u.email = 'user@3dprint.local'
WHERE NOT EXISTS (SELECT 1 FROM models m WHERE m.modelname = v.n);

INSERT INTO userprinters (specid, ownerid, printerstatus)
SELECT s.specid, u.userid, 'Free'
FROM printerspecs s JOIN users u ON u.email = 'user@3dprint.local'
WHERE s.modelname IN ('Ender 3 V3', 'P1S')
  AND NOT EXISTS (SELECT 1 FROM userprinters p WHERE p.ownerid = u.userid AND p.specid = s.specid);

INSERT INTO usermaterials (ownerid, materialtype, color, remaininggrams)
SELECT u.userid, v.t, v.c, v.g
FROM (VALUES ('PLA', 'Белый', 1000), ('PETG', 'Чёрный', 750), ('ABS', 'Красный', 150)) v(t, c, g)
JOIN users u ON u.email = 'user@3dprint.local'
WHERE NOT EXISTS (SELECT 1 FROM usermaterials m WHERE m.ownerid = u.userid AND m.materialtype = v.t AND m.color = v.c);

-- Реестр рисков безопасности (задание 12 УП 04.01).
-- Вероятность: 1..5; ущерб: Низкий=1, Средний=2, Высокий=3, Критический=4;
-- уровень риска = вероятность × ущерб  (1–4 низкий, 5–8 средний, 9–12 высокий, 13+ критический)
INSERT INTO securityrisks (riskname, risklevel, probability, damage, prevention)
SELECT * FROM (VALUES
 ('Подбор пароля пользователя (brute force)',      'Высокий',     4, 'Высокий',     'Автоблокировка после 5 неудачных попыток (trg_login_attempt), BCrypt-хэши паролей'),
 ('SQL-инъекция через поля ввода',                  'Средний',     2, 'Критический', 'Только параметризованные запросы PreparedStatement, проверка ввода'),
 ('Потеря данных при сбое диска/сервера',           'Высокий',     3, 'Критический', 'Ежедневный pg_dump по расписанию, хранение копий на отдельном носителе'),
 ('Превышение прав сотрудником',                    'Средний',     2, 'Высокий',     'Роли db_viewer/db_operator/db_admin, принцип наименьших привилегий'),
 ('Утечка строки подключения с паролем',            'Средний',     3, 'Средний',     'Пароли в config.properties вне репозитория (.gitignore), отдельная роль app_user'),
 ('Несанкционированное изменение данных',           'Низкий',      1, 'Высокий',     'Журнал аудита AuditLog, триггеры на изменение статусов'),
 ('Отказ в обслуживании из-за переполнения журнала','Низкий',      2, 'Низкий',      'Периодическая очистка LoginAttempts старше 90 дней')
) v(n, l, p, d, pr)
WHERE NOT EXISTS (SELECT 1 FROM securityrisks r WHERE r.riskname = v.n);
