# Установка и запуск проекта на новом компьютере

Инструкция рассчитана на чистый компьютер с Windows, macOS или Linux. Для запуска КР №3 локальная установка PostgreSQL не нужна: база и backend запускаются через Docker.

## 1. Что необходимо установить

### Для запуска КР №3

- Git;
- Docker с командой `docker compose`;
- любой современный браузер.

На Windows и macOS удобнее использовать Docker Desktop. На Linux можно использовать Docker Engine и Docker Compose plugin.

Проверка установки:

```shell
git --version
docker --version
docker compose version
```

Перед запуском проекта Docker Desktop или Docker Engine должен работать. Команда ниже должна вернуть информацию о сервере без ошибки:

```shell
docker info
```

### Дополнительно для запуска JavaFX и локальной сборки

- JDK 21;
- Maven 3.9 или новее;
- IDE по выбору, например IntelliJ IDEA.

Проверка:

```shell
java -version
mvn -version
```

В выводе Maven должна использоваться Java 21. Для запуска backend через Docker локальные Java и Maven не требуются: сборка выполняется внутри Docker image.

## 2. Получение проекта

```shell
git clone https://github.com/hsugvusrihgvir/uni-pcs-5-museum.git
cd uni-pcs-5-museum
git switch dev-04
```

Все следующие команды, если не написано обратное, выполняются из корня проекта — каталога, где находятся `.env.example`, `pom.xml` и папка `backend`.

## 3. Создание `.env`

`.env` содержит локальные настройки и секреты, поэтому он не хранится в Git. Создайте его из примера.

Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Windows Command Prompt:

```bat
copy .env.example .env
```

macOS или Linux:

```shell
cp .env.example .env
```

После копирования откройте `.env` и проверьте значения.

### Связанные параметры PostgreSQL

Параметры с префиксом `POSTGRES_` используются Docker Compose и backend. Параметры `DB_` использует JavaFX-приложение. Чтобы оба приложения работали с одной базой, значения должны соответствовать друг другу:

```dotenv
DB_HOST=localhost
DB_PORT=55432
DB_NAME=museum_db
DB_USER=museum_app
DB_PASSWORD=museum_dev_password

POSTGRES_DB=museum_db
POSTGRES_USER=museum_app
POSTGRES_PASSWORD=museum_dev_password
POSTGRES_PORT=55432
```

То есть:

- `DB_PORT` должен совпадать с `POSTGRES_PORT`;
- `DB_NAME` — с `POSTGRES_DB`;
- `DB_USER` — с `POSTGRES_USER`;
- `DB_PASSWORD` — с `POSTGRES_PASSWORD`.

Если порт `55432` занят, измените одновременно `DB_PORT` и `POSTGRES_PORT`, например на `55433`.

### Настройки backend

```dotenv
APP_PORT=8080
BOOTSTRAP_ADMIN_EMAIL=admin@museum.local
BOOTSTRAP_ADMIN_NAME=Museum Administrator
BOOTSTRAP_ADMIN_PASSWORD=MuseumAdmin2026!
JWT_SECRET_BASE64=...
```

- `APP_PORT` — адрес web-интерфейса и REST API на компьютере;
- `BOOTSTRAP_ADMIN_*` — первоначальная учётная запись администратора;
- `JWT_SECRET_BASE64` — Base64-секрет для подписи токенов.

Значения из `.env.example` подходят для локальной демонстрации. Для реального развёртывания пароли и JWT-секрет нужно заменить.

Новый JWT-секрет можно создать так.

Windows PowerShell:

```powershell
$bytes = New-Object byte[] 64
$generator = [Security.Cryptography.RandomNumberGenerator]::Create()
$generator.GetBytes($bytes)
$generator.Dispose()
[Convert]::ToBase64String($bytes)
```

macOS или Linux:

```shell
openssl rand -base64 64
```

Полученную строку укажите после `JWT_SECRET_BASE64=` без кавычек.

## 4. Первый запуск КР №3

Убедитесь, что Docker запущен.

### Windows PowerShell

```powershell
powershell -ExecutionPolicy Bypass -File .\backend\start-compose.ps1
```

### macOS или Linux

```shell
sh ./backend/start-compose.sh
```

### Универсальная команда без скрипта

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml up -d --build --wait
```

При первом запуске Docker скачивает images PostgreSQL, Maven и Java, затем собирает backend. Это может занять несколько минут и требует подключения к интернету.

Запускаются два контейнера:

- `postgres` — PostgreSQL 17;
- `backend` — Spring Boot REST API и web-интерфейс.

Flyway автоматически выполняет миграции:

1. `V1__create_backend_schema.sql` создаёт или дополняет таблицы;
2. `V2__add_test_data.sql` добавляет начальные данные.

## 5. Проверка запуска

Проверить контейнеры:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml ps
```

У `postgres` и `backend` должно быть состояние `healthy`.

Открыть в браузере:

| Назначение | Адрес при стандартном `APP_PORT=8080` |
|---|---|
| Web-интерфейс | <http://localhost:8080/> |
| Swagger UI | <http://localhost:8080/swagger-ui.html> |
| OpenAPI JSON | <http://localhost:8080/v3/api-docs> |
| Healthcheck | <http://localhost:8080/actuator/health> |
| PostgreSQL для внешних клиентов | `jdbc:postgresql://localhost:55432/museum_db` |

Проверить healthcheck из терминала.

Windows PowerShell:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

macOS или Linux:

```shell
curl http://localhost:8080/actuator/health
```

Ожидаемый результат содержит:

```json
{"status":"UP"}
```

Если в `.env` изменён `APP_PORT`, замените `8080` во всех адресах на своё значение.

## 6. Первый вход

Откройте <http://localhost:8080/> и войдите с данными:

```text
BOOTSTRAP_ADMIN_EMAIL
BOOTSTRAP_ADMIN_PASSWORD
```

Значения берутся из вашего `.env`. При первом входе система потребует заменить временный пароль.

Администратор создаётся только один раз. Если база уже существует, изменение `BOOTSTRAP_ADMIN_PASSWORD` в `.env` не меняет пароль существующей учётной записи.

## 7. Использование Swagger

Swagger UI открывается без авторизации, чтобы документация могла загрузиться. Сами защищённые методы API по-прежнему требуют JWT и проверяют роли.

1. Сначала войдите через web-интерфейс и замените временный пароль.
2. В Swagger выполните `POST /api/auth/login` с email и новым паролем.
3. Скопируйте `accessToken` из ответа.
4. Нажмите `Authorize`.
5. Вставьте access token. Префикс `Bearer` Swagger добавит автоматически.

После этого можно выполнять разрешённые для администратора запросы.

## 8. Просмотр логов

Все логи backend:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml logs backend
```

Следить за новыми сообщениями:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml logs -f backend
```

Логи PostgreSQL:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml logs postgres
```

## 9. Остановка и повторный запуск

Остановка без удаления данных:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml down
```

Повторный запуск:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml up -d --wait
```

После изменения Java-кода backend нужно пересобрать image:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml up -d --build --wait
```

Данные PostgreSQL находятся в Docker volume и сохраняются после обычного `down`.

## 10. Полный сброс тестовой базы

Внимание: следующая команда безвозвратно удаляет данные контейнерной PostgreSQL этого проекта.

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml down -v
```

Используйте её только для тестовой базы, когда данные не нужно сохранять. При следующем `up` база будет создана заново, Flyway повторно выполнит все миграции, а bootstrap создаст администратора с текущими значениями из `.env`.

## 11. Запуск JavaFX-приложения КР №2

Для JavaFX нужны JDK 21 и Maven. PostgreSQL должен быть уже запущен через Docker.

Убедитесь, что `DB_*` в `.env` совпадают с `POSTGRES_*`, затем из корня проекта выполните:

```shell
mvn javafx:run
```

JavaFX-приложение запускается на компьютере как обычная desktop-программа и подключается напрямую к PostgreSQL через JDBC. В Docker оно не запускается.

Если приложение запускается из IntelliJ IDEA, working directory должен указывать на корень проекта, иначе библиотека dotenv не найдёт `.env`.

## 12. Проверка и запуск backend без Docker

Из каталога `backend`:

```shell
cd backend
mvn test
mvn clean package
```

Эти команды проверяют компиляцию и тесты. Для запуска JAR без Docker дополнительно нужна доступная PostgreSQL и переменные окружения:

- `SPRING_DATASOURCE_URL`;
- `SPRING_DATASOURCE_USERNAME`;
- `SPRING_DATASOURCE_PASSWORD`;
- `JWT_SECRET_BASE64`;
- `BOOTSTRAP_ADMIN_EMAIL`;
- `BOOTSTRAP_ADMIN_PASSWORD`.

Spring Boot не читает корневой `.env` напрямую. При запуске без Docker параметры нужно передать системными переменными.

Сначала установите PostgreSQL, подключитесь под администратором и создайте пользователя и базу:

```sql
CREATE USER museum_app WITH PASSWORD 'museum_dev_password';
CREATE DATABASE museum_db OWNER museum_app;
```

Windows PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/museum_db"
$env:SPRING_DATASOURCE_USERNAME="museum_app"
$env:SPRING_DATASOURCE_PASSWORD="museum_dev_password"
$env:JWT_SECRET_BASE64="Q2hhbmdlVGhpc0RldmVsb3BtZW50U2VjcmV0QmVmb3JlUHJvZHVjdGlvblVzZVNpeHR5Rm91ckJ5dGVzISE="
$env:BOOTSTRAP_ADMIN_EMAIL="admin@museum.local"
$env:BOOTSTRAP_ADMIN_NAME="Museum Administrator"
$env:BOOTSTRAP_ADMIN_PASSWORD="MuseumAdmin2026!"

cd backend
mvn spring-boot:run
```

macOS или Linux:

```shell
export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/museum_db"
export SPRING_DATASOURCE_USERNAME="museum_app"
export SPRING_DATASOURCE_PASSWORD="museum_dev_password"
export JWT_SECRET_BASE64="Q2hhbmdlVGhpc0RldmVsb3BtZW50U2VjcmV0QmVmb3JlUHJvZHVjdGlvblVzZVNpeHR5Rm91ckJ5dGVzISE="
export BOOTSTRAP_ADMIN_EMAIL="admin@museum.local"
export BOOTSTRAP_ADMIN_NAME="Museum Administrator"
export BOOTSTRAP_ADMIN_PASSWORD="MuseumAdmin2026!"

cd backend
mvn spring-boot:run
```

Flyway создаст таблицы и тестовые данные в локальной PostgreSQL. Если локальная база работает не на порту `5432`, укажите фактический порт в `SPRING_DATASOURCE_URL`.

## 13. Обновление проекта на другом компьютере

Перед обновлением убедитесь, что ваши локальные изменения сохранены.

```shell
git switch dev-04
git pull
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml up -d --build --wait
```

Новые Flyway-миграции применятся автоматически. Не удаляйте существующий volume без необходимости.

## 14. Типовые проблемы

### `Cannot connect to the Docker daemon` или ошибка Docker API

Docker Desktop или Docker Engine не запущен либо ещё загружается.

1. Запустите Docker.
2. Дождитесь состояния `Running`.
3. Проверьте `docker info`.
4. Если Docker возвращает внутреннюю ошибку API, перезапустите Docker Desktop.

Если Compose сообщает, что параметр `--wait` неизвестен, обновите Docker Desktop или Docker Compose. Временно можно убрать `--wait`, дождаться запуска контейнеров и проверить их командой `docker compose ... ps`.

### Файл `.env` не найден

Создайте его в корне проекта, а не в папке `backend`:

```powershell
Copy-Item .env.example .env
```

### Порт уже занят

Если занят `8080`, измените `APP_PORT`. Если занят `55432`, измените одновременно `POSTGRES_PORT` и `DB_PORT`.

После изменения снова запустите Compose.

### Backend не становится `healthy`

Посмотрите логи:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml logs backend
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml logs postgres
```

### После изменения пароля PostgreSQL backend не подключается

Официальный image PostgreSQL применяет `POSTGRES_USER`, `POSTGRES_PASSWORD` и `POSTGRES_DB` только при создании пустого volume. Изменение `.env` не меняет пользователя в уже существующей базе.

Для тестовой базы можно выполнить полный сброс из раздела 10. Если данные нужны, не удаляйте volume — измените пароль пользователя SQL-командой или верните прежнее значение в `.env`.

### Новый временный пароль администратора не применяется

Bootstrap не перезаписывает существующего пользователя. Используйте функцию сброса пароля администратором или полностью пересоздайте только тестовую базу.

### HTTP 401

Токен отсутствует, истёк или имеет неверную подпись. Выполните вход заново.

### HTTP 403

Пользователь авторизован, но не имеет необходимой роли либо ещё не заменил временный пароль.

### JavaFX не видит `.env`

Запускайте Maven из корня проекта. В IDE установите корень проекта как working directory.

### Maven использует неправильную Java

Проверьте `mvn -version`. В строке Java version должна быть версия 21. При необходимости исправьте `JAVA_HOME` и перезапустите терминал.

## 15. Что кратко продемонстрировать на защите

Рекомендуемый порядок демонстрации:

1. Показать `docker compose ps`: контейнеры `postgres` и `backend` имеют состояние `healthy`.
2. Открыть `/actuator/health` и web-интерфейс.
3. Войти администратором и показать обязательную смену временного пароля.
4. Создать, открыть и изменить бронирование; отдельно показать понятную ошибку при неверных данных.
5. Показать поиск, фильтрацию, сортировку и пагинацию.
6. Архивировать бронирование и восстановить его; выполнить одну массовую операцию.
7. Добавить заметку, показать CSV-экспорт и предварительную проверку импорта.
8. Открыть аналитику, управление пользователями и журнал аудита.
9. Открыть Swagger, авторизоваться через JWT и выполнить один запрос.
10. Показать Flyway-миграции и результат команды `mvn test`.

Во время демонстрации кратко объяснить путь операции:

```text
Web-интерфейс → REST Controller → Service → Repository → Hibernate/JDBC → PostgreSQL
```

Также нужно уметь назвать назначение Controller, Service, Repository, DTO, Entity, JWT, Flyway и Docker.
