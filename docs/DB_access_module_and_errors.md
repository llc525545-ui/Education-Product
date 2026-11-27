# Модуль доступа к БД — описание и список ожидаемых ошибок (УП 01.02, задание 2)

## Описание модуля

Модуль доступа к данным приложения «3D Print Service» (пакеты `ru.up.pustobaev.database` и `ru.up.pustobaev.dao`)
изолирует работу с PostgreSQL от интерфейса и бизнес-логики.

| Класс | Назначение |
|---|---|
| `DatabaseConnection` | Открытие подключения по параметрам `db.url`, `db.user`, `db.password` из `config.properties`; тайм-ауты `connectTimeout` / `socketTimeout`; повтор открытия при временной недоступности сервера |
| `RetryPolicy` | Механизм повторных попыток (по умолчанию 3 попытки, задержка 500 → 1000 мс), классификация ошибок по SQLSTATE |
| `BaseDAO` | Общие методы `query`, `queryOne`, `update`: параметризованные запросы (`PreparedStatement`), журналирование, перевод `SQLException` в `DataAccessException` с понятным сообщением |
| `UserDAO`, `Model3DDAO`, `CategoryDAO`, `PrinterSpecDAO`, `UserPrinterDAO`, `UserMaterialDAO`, `PrintJobDAO`, `AuditDAO` | CRUD-операции над таблицами, вызов функций и процедур БД (`fn_startprintjob`, `usp_unlockuser`, `fn_account_state`) |
| `DataAccessException` | Непроверяемое исключение слоя данных: техническая причина (`cause`) + сообщение пользователю |

Бизнес-правила, критичные для целостности, дублируются в БД: CHECK-ограничения, внешние ключи, UNIQUE (Email),
транзакционная функция `fn_startprintjob`, триггеры `trg_login_attempt`, `trg_job_endtime`, `trg_audit_printer_status`.

## Список ожидаемых ошибок

| № | Тип | Где | Описание | Как проявляется (SQLSTATE) | Обработка |
|---|---|---|---|---|---|
| 1 | Синтаксическая | `CategoryDAO.getAll` | опечатка в ключевом слове: `SELEC CategoryID ...` | 42601 syntax_error | исключение `DataAccessException`, запись SEVERE в журнал с текстом запроса |
| 2 | Синтаксическая | `UserDAO.findForLogin` | неверное имя столбца `Emial` | 42703 undefined_column | то же; обнаруживается автотестами до выпуска |
| 3 | Синтаксическая | `PrintJobDAO.stats` | пропущена запятая / скобка в подзапросе | 42601 | то же |
| 4 | Логическая | `PrintJobDAO.BASE_SELECT` | `JOIN Models m ON pj.UserID = m.ModelID` вместо `pj.ModelID` | ошибки нет, в задании выводится чужая модель | тест-кейс сверки названия модели с ModelID |
| 5 | Логическая | `PrintJobDAO.BASE_SELECT` | `INNER JOIN` вместо `LEFT JOIN` — задания удалённых катушек пропадают из списка | ошибки нет, число строк меньше `COUNT(*)` | сравнение количества строк с `SELECT COUNT(*) FROM PrintJobs` |
| 6 | Логическая | `PrintJobDAO.stats` | расход пластика считается с учётом `Failed`-заданий | завышенная статистика | условие `JobStatus <> 'Failed'` |
| 7 | Логическая | `Model3DDAO.getApproved` | условие `ModerationStatus <> 'Rejected'` пропускает модели «на модерации» | печать неодобренной модели | `= 'Approved'` + проверка в `fn_startprintjob` |
| 8 | Логическая | `UserDAO.findForLogin` | сравнение `Email = ?` без `lower()` | пользователь `Admin@...` не может войти | `lower(Email) = lower(?)` |
| 9 | Времени выполнения | `DatabaseConnection` | сервер PostgreSQL не запущен / неверный порт | 08001 | 3 попытки с задержкой, затем «нет соединения с сервером БД» |
| 10 | Времени выполнения | любой запрос | обрыв соединения во время выполнения | 08006, 57P01 | чтение повторяется, запись — нет (результат неизвестен) |
| 11 | Времени выполнения | `UserDAO.add` | повторная регистрация того же Email | 23505 unique_violation | «такая запись уже существует» |
| 12 | Времени выполнения | `UserDAO.delete`, `CategoryDAO.delete` | удаление записи, на которую ссылаются другие таблицы | 23503 foreign_key_violation | «запись используется в других таблицах» |
| 13 | Времени выполнения | `UserMaterialDAO.add` | отрицательный остаток пластика / прогресс > 100 | 23514 check_violation | «значение нарушает ограничение» |
| 14 | Времени выполнения | `UserDAO.add` | `NULL` в поле `FIO` (NOT NULL) | 23502 not_null_violation | «не заполнено обязательное поле» |
| 15 | Времени выполнения | `Model3DDAO.add` | название модели длиннее 150 символов | 22001 string_data_right_truncation | «значение слишком длинное для поля» |
| 16 | Времени выполнения | `PrintJobDAO.startJob` | одновременный запуск на одном принтере, взаимоблокировка | 40P01 deadlock_detected | транзакция повторяется автоматически |
| 17 | Времени выполнения | любой запрос | «зависший» запрос / блокировка строки другим сеансом | 57014 / socketTimeout | «превышено время ожидания ответа сервера БД» |
| 18 | Времени выполнения | `PrintJobDAO.startJob` | нарушение бизнес-правила (принтер занят, мало пластика) | P0001 raise_exception | текст из `RAISE EXCEPTION` показывается пользователю |
| 19 | Времени выполнения | любой DAO | у роли нет прав на таблицу | 42501 insufficient_privilege | «недостаточно прав доступа» |
| 20 | Времени выполнения | `DatabaseConnection` | превышен `max_connections` сервера | 53300 too_many_connections | повтор открытия подключения, затем сообщение «сервер БД перегружен» |
