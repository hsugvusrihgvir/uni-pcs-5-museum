# Информационная система музея

Учебный проект последовательно развивает одну информационную систему:

- КР №1 — консольное Java-приложение и JDBC;
- КР №2 — настольное JavaFX-приложение с JDBC;
- КР №3 — Spring Boot backend, REST API и web-интерфейс.

Основная сущность системы — бронирование посещения выставки.

## Быстрый запуск КР №3

Для запуска КР №3 достаточно Git и работающего Docker с командой `docker compose`. JDK 21 и Maven 3.9 или новее нужны для локальной сборки и запуска JavaFX.

1. Создать в корне проекта `.env` на основе `.env.example`.
2. Запустить Docker Desktop или Docker Engine.
3. Из корня проекта выполнить:

```shell
docker compose --project-directory . --env-file .env -f backend/docker-compose.yml up -d --build --wait
```

После запуска доступны:

- web-интерфейс — <http://localhost:8080/>;
- Swagger UI — <http://localhost:8080/swagger-ui.html>;
- healthcheck — <http://localhost:8080/actuator/health>;
- PostgreSQL — `jdbc:postgresql://localhost:55432/museum_db`.

Подробная инструкция: [docs/SETUP.md](docs/SETUP.md).

## Запуск JavaFX-приложения КР №2

Когда PostgreSQL уже запущен, из корня проекта выполнить:

```powershell
mvn javafx:run
```
