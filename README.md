# Cloud Storage Diploma Project

REST-сервис облачного хранилища на Spring Boot для дипломной работы. Проект реализует авторизацию по `auth-token`, загрузку, скачивание, переименование, удаление и просмотр списка файлов пользователя. Контракт собран по спецификации `CloudServiceSpecification.yaml`.

## Реализовано

- Spring Boot REST API на `http://localhost:8080`
- Авторизация `POST /login` и деактивация токена через `POST /logout`
- Работа с файлами:
  - `POST /file` загрузка
  - `GET /file` скачивание
  - `PUT /file` переименование
  - `DELETE /file` удаление
  - `GET /list` просмотр списка
- Хранение пользователей, токенов и метаданных файлов в PostgreSQL
- Хранение содержимого файлов на диске
- Настройки в `application.yml`
- Unit-тесты на Mockito
- Интеграционный тест на Testcontainers
- Dockerfile и `docker-compose.yml`

## Архитектура

### Схема компонентов

1. FRONT отправляет запросы на `BACKEND`.
2. BACKEND валидирует `auth-token`.
3. Метаданные пользователей и файлов хранятся в PostgreSQL.
4. Содержимое файлов хранится в файловой системе по пути из `app.storage.location`.

### Таблицы

- `app_users`
  - `id`
  - `login`
  - `password_hash`
- `auth_tokens`
  - `id`
  - `token`
  - `active`
  - `created_at`
  - `user_id`
- `stored_files`
  - `id`
  - `filename`
  - `storage_path`
  - `size`
  - `created_at`
  - `owner_id`

## Учетные записи по умолчанию

В `application.yml` и `docker-compose.yml` уже добавлены пользователи:

- `user@mail.com / password`
- `admin@mail.com / admin`

## Тесты

После установки Maven:

```powershell
mvn test
```

Интеграционные тесты требуют запущенного Docker Desktop, потому что используют Testcontainers.

