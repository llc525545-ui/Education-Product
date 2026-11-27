# 3D Print Service 2.0

Настольное приложение (JavaFX + PostgreSQL) для учёта 3D-моделей, принтеров, катушек пластика
и симуляции процесса 3D-печати. Версия 2.0: переход на PostgreSQL, новый интерфейс,
автоблокировка при подборе пароля, встроенный REST API, журнал работы, экспорт в CSV, модульные тесты.

## Быстрый старт
1. Установите PostgreSQL 16/17 и JDK 17+.
2. Создайте БД и выполните скрипты (по порядку):
   ```
   psql -U postgres -c "CREATE DATABASE \"3dprint\""
   psql -U postgres -d 3dprint -f db/01_schema.sql
   psql -U postgres -d 3dprint -f db/02_security.sql
   psql -U postgres -d 3dprint -f db/03_seed.sql
   ```
   Скрипты идемпотентны: их можно выполнять и поверх существующей базы `3dprint` — данные сохранятся.
3. Скопируйте `config.properties.example` в `config.properties` и укажите пароль PostgreSQL.
4. Запуск: в IntelliJ IDEA — панель Maven → Plugins → javafx → `javafx:run`, или `mvn javafx:run`.

Учётные записи из сид-данных: `admin@3dprint.local / admin123` (администратор),
`user@3dprint.local / user123` (пользователь).

## Тесты
* `mvn test` — 42 модульных и интеграционных теста (JUnit 4).
* `psql -U postgres -d 3dprint -f db/tests/db_tests.sql` — 9 тестов процедур, триггеров и ограничений БД.
* `mvn checkstyle:check`, `mvn spotbugs:check` — статический анализ.

## REST API (http://127.0.0.1:8085/api, заголовок `X-Api-Key`)
| Метод | Путь | Описание |
|---|---|---|
| GET | /health | состояние сервиса и БД (без ключа) |
| GET | /models | одобренные модели |
| GET | /stats | сводная статистика |
| GET | /users/{id}/jobs | задания пользователя |
| POST | /jobs | запуск печати `{"userId","modelId","printerId","materialId"}` → 201 / 400 / 409 |

Коллекция Postman: `postman/3DPrintService_API.postman_collection.json`.

## Резервное копирование
`scripts/backup_db.bat` — pg_dump + pg_dumpall --globals-only с хранением 14 дней;
`scripts/register_backup_task.bat` — ежедневный запуск в 23:00 через Планировщик заданий Windows.

## Журнал
`logs/app-0.log` (ротация 5 × 1 МБ). Уровень задаётся параметром `log.level`.
