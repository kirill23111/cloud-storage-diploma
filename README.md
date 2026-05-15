# Cloud Storage Diploma Project

REST-сервис облачного хранилища на Spring Boot для дипломной работы. Проект реализует авторизацию по `auth-token`, загрузку, скачивание, переименование, удаление и просмотр списка файлов пользователя. Контракт собран по спецификации `CloudServiceSpecification (1).yaml`.

## Что уже реализовано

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

Для тестового профиля:

- `test@mail.com / secret`

## Запуск через Docker

Это основной способ запуска, если на компьютере нет локально установленного Maven.

1. Установить Docker Desktop.
2. Перейти в папку проекта:

```powershell
cd C:\Users\Kirill\Documents\Playground\cloud-storage-diploma
```

3. Собрать и поднять приложение:

```powershell
docker compose up --build
```

4. Проверить, что сервис доступен по адресу:

`http://localhost:8080`

## Запуск из VS Code

Полноценно делать проект в VS Code можно. Для удобной работы лучше поставить расширения:

- `Extension Pack for Java`
- `Spring Boot Extension Pack`
- `Docker`

Также нужны:

- JDK 21+ или 17+
- Docker Desktop
- Maven или запуск через Docker

Если Maven позже будет установлен локально, команды будут такими:

```powershell
cd C:\Users\Kirill\Documents\Playground\cloud-storage-diploma
mvn spring-boot:run
```

## Проверка через curl

### 1. Логин

```powershell
curl -X POST http://localhost:8080/login `
  -H "Content-Type: application/json" `
  -d "{\"login\":\"user@mail.com\",\"password\":\"password\"}"
```

Ожидаемо вернётся JSON с полем `auth-token`.

### 2. Загрузка файла

```powershell
curl -X POST "http://localhost:8080/file?filename=test.txt" `
  -H "auth-token: <TOKEN>" `
  -F "file=@C:\path\to\test.txt"
```

### 3. Получение списка

```powershell
curl -X GET "http://localhost:8080/list?limit=10" `
  -H "auth-token: <TOKEN>"
```

### 4. Переименование

```powershell
curl -X PUT "http://localhost:8080/file?filename=test.txt" `
  -H "auth-token: <TOKEN>" `
  -H "Content-Type: application/json" `
  -d "{\"filename\":\"renamed.txt\"}"
```

### 5. Скачивание

```powershell
curl -X GET "http://localhost:8080/file?filename=renamed.txt" `
  -H "auth-token: <TOKEN>" `
  --output renamed.txt
```

### 6. Удаление

```powershell
curl -X DELETE "http://localhost:8080/file?filename=renamed.txt" `
  -H "auth-token: <TOKEN>"
```

### 7. Logout

```powershell
curl -X POST "http://localhost:8080/logout" `
  -H "auth-token: <TOKEN>"
```

## Проверка с FRONT

1. Скачать и запустить FRONT по его README.
2. В файле `.env` фронта установить:

```env
VUE_APP_BASE_URL=http://localhost:8080
```

Важно: для этого проекта `VUE_APP_BASE_URL` должен указывать просто на корень backend, без добавления `/cloud`.

3. Перезапустить FRONT:

```powershell
npm run serve
```

4. Проверить сценарий полностью:
   - вход под `user@mail.com / password`
   - загрузка файла
   - отображение файла в списке
   - удаление файла
   - выход из системы

## Тесты

После установки Maven:

```powershell
mvn test
```

Интеграционные тесты требуют запущенного Docker Desktop, потому что используют Testcontainers.

## Что показать на защите

1. Структуру проекта и `application.yml`
2. Сущности БД и объяснение, что метаданные лежат в PostgreSQL, а сами файлы на диске
3. Работу `login`, `upload`, `list`, `rename`, `download`, `delete`, `logout`
4. Unit- и integration-тесты
5. Запуск через Docker Compose
6. Подключение FRONT без изменения backend-кода

## Что ещё можно улучшить

- добавить Swagger UI
- заменить `ddl-auto: update` на миграции Flyway
- добавить ограничение срока жизни токенов
- добавить отдельный слой логирования запросов
