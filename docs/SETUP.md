# Подготовка и запуск проекта

## Необходимые программы

- Docker Desktop;
- JDK 21;
- Maven 3.9 или новее;
- IDE по выбору, например IntelliJ IDEA.

## Настройка окружения

1. Клонировать репозиторий и перейти в его корень.
2. Создать `.env` на основе `.env.example`.
3. При необходимости изменить в `.env` пароль PostgreSQL, временный пароль администратора и JWT-секрет.

Файл `.env` содержит локальные настройки и не добавляется в Git. Файл `.env.example` содержит пример всех необходимых переменных.

## Запуск КР №3 через Docker

Сначала запустить Docker Desktop, затем выполнить из корня проекта:

```powershell
powershell -ExecutionPolicy Bypass -File .\backend\start-compose.ps1
```

Этот скрипт запускает команду:

```powershell
docker compose --env-file .env -f backend/docker-compose.yml up -d --build --wait
```

Через Docker Compose запускаются:

- `postgres` — PostgreSQL 17;
- `backend` — Spring Boot backend и статический web-интерфейс.

При первом запуске Flyway автоматически выполняет миграции из `backend/src/main/resources/db/migration`:

1. `V1__create_backend_schema.sql` создаёт и дополняет схему;
2. `V2__add_test_data.sql` добавляет начальные тестовые данные.

## Проверка запуска

Проверить контейнеры:

```powershell
docker compose --env-file .env -f backend/docker-compose.yml ps
```

У контейнеров `postgres` и `backend` должно быть состояние `healthy`.

Адреса системы:

| Назначение | Адрес |
|---|---|
| Web-интерфейс | <http://localhost:8080/> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Healthcheck | <http://localhost:8080/actuator/health> |
| PostgreSQL | `jdbc:postgresql://localhost:55432/museum_db` |

Посмотреть логи backend:

```powershell
docker compose --env-file .env -f backend/docker-compose.yml logs backend
```

## Первый вход

Email и временный пароль администратора берутся из `.env`:

```text
BOOTSTRAP_ADMIN_EMAIL
BOOTSTRAP_ADMIN_PASSWORD
```

Администратор создаётся при первом запуске на пустой базе. После входа система требует заменить временный пароль.

## Запуск JavaFX-приложения КР №2

PostgreSQL из Docker опубликован на порту `55432`. Параметры `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` и `DB_PASSWORD` в `.env` должны соответствовать параметрам контейнера.

После запуска PostgreSQL выполнить из корня проекта:

```powershell
mvn javafx:run
```

JavaFX-приложение запускается локально и подключается к PostgreSQL напрямую через JDBC. Оно не является Docker-контейнером.

## Проверка backend без Docker

Из каталога `backend` можно выполнить:

```powershell
mvn test
mvn clean package
```

Для полного запуска без Docker требуется доступная PostgreSQL и переменные `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, а также настройки JWT и администратора.

## Остановка

```powershell
docker compose --env-file .env -f backend/docker-compose.yml down
```

Обычная остановка не удаляет данные PostgreSQL. Не используйте `down -v`, если данные нужно сохранить: параметр `-v` удаляет Docker volume вместе с базой.
