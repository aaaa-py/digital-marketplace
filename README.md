# Digital Marketplace · Маркетплейс цифровых товаров

Вариант № 17 · Лабораторная работа № 5 · Ветка `lab-05`

Цель — соединить поток уведомлений на Reactor с существующей системой покупок.

[ЛР 1](docs/lab-01.md) · [ЛР 2](docs/lab-02.md) · [ЛР 3](docs/lab-03.md) · [ЛР 4](docs/lab-04.md) · [ЛР 5](docs/lab-05.md) · [Postman](postman/digital-marketplace.postman_collection.json) · [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [OpenAPI](http://localhost:8080/v3/api-docs)

## Быстрый старт

Нужен JDK 21. Проверьте `java -version` и JAVA_HOME. Maven 3.9.12 загрузит Wrapper. В Windows PowerShell заменяйте `./mvnw` на `.\mvnw.cmd`.
Нужен Docker с Compose v2. При первом запуске скопируйте `.env.example` в `.env` и задайте собственный POSTGRES_PASSWORD. Файл читают и Compose, и приложение. Для каждой ЛР используйте отдельное имя проекта Compose в .env (например, COMPOSE_PROJECT_NAME=marketplace5) или обновляйтесь по порядку. Перед переключением версии остановите сервисы командой `docker compose down`. Данные остаются в томах.

```sh
docker compose up -d --wait
```

```sh
./mvnw clean verify
./mvnw spring-boot:run
```

## Устройство приложения

Java 21, Spring Boot 3.5, Spring MVC, Jakarta Validation, springdoc OpenAPI, Spring Data JPA, Hibernate, Flyway, PostgreSQL, Spring Cache и Redis, Spring Kafka, Spring WebFlux и Project Reactor. В контроллерах проверяются DTO и параметры. Сервисы принимают решения, репозитории работают с данными. Ошибки обрабатывает `ApiExceptionHandler`. Все зависимости передаются через конструкторы.

- Каталог хранит карточку `DigitalProduct` с ценой BigDecimal и версией, а также файлы `ProductFile`. Публичны только метаданные. Демонстрационные URL на example.org условны.
- Покупатель `Customer` регистрируется с уникальным email. `Purchase` фиксирует текущую цену и время в UTC. Оплата имитируется статусом COMPLETED. Повторная покупка и удаление купленного товара дают 409.
- `ProductAccess` связывает покупку, покупателя и товар. Выдача асинхронная. После 201 дождитесь появления productId в списке доступа. До этого ссылки возвращают 403. Идентификатор клиента не подтверждает личность. Используйте API только в учебной среде.

## HTTP API

| Метод | Путь | Успешный ответ |
|---|---|---|
| POST | /api/products | 201, новый товар |
| GET | /api/products | 200, каталог |
| GET | /api/products/{id} | 200, карточка |
| PUT | /api/products/{id} | 200, полная замена полей |
| DELETE | /api/products/{id} | 204, пустое тело |
| POST | /api/products/{id}/files | 201, метаданные |
| GET | /api/products/{id}/files | 200, метаданные файлов |
| POST | /api/customers | 201, покупатель |
| GET | /api/customers/{id} | 200, покупатель |
| POST | /api/purchases | 201, чек |
| GET | /api/purchases/{id} | 200, покупка |
| GET | /api/customers/{id}/purchases | 200, история |
| GET | /api/customers/{id}/access | 200, права доступа |
| GET | /api/customers/{customerId}/access/{productId}/files | 200, ссылки после проверки права |
| GET | /api/reactive/products | 200, каталог |
| GET | /api/reactive/products/{id} | 200, товар |

Ошибки валидации и неизвестные поля дают 400, отсутствующие объекты — 404. Подробности в поле detail.

## Демонстрация

В новой базе первый товар — книга с файлом. Подставляйте фактические ID из ответов. Команды для Bash или Git Bash.

```sh
api=http://localhost:8080/api
curl "$api/products"
curl "$api/products/1/files"
curl -H 'Content-Type: application/json' -d '{"name":"Beat","description":"Drum loop","category":"Music","price":120.50,"version":"1.0"}' "$api/products"
curl -H 'Content-Type: application/json' -d '{"name":"Mira","email":"mira@example.org"}' "$api/customers"
# На чистом старте уже есть демонстрационный покупатель с ID 1.
curl -H 'Content-Type: application/json' -d '{"customerId":1,"productId":1}' "$api/purchases"
curl "$api/customers/1/access"
curl "$api/customers/1/access/1/files"
```

В Postman импортируйте коллекцию и выполните её по порядку через Collection Runner. Скрипты сохранят ID из ответов.

## Проверка

Локально на JDK 21 команда Maven Wrapper `clean verify` собрала JAR. Пройдено тестов — 20, без пропусков. JUnit 5 и MockMvc проверяют HTTP-контракты, ошибки и Swagger. StartupTest поднимает приложение на случайном порту и читает каталог по HTTP. На PostgreSQL 16, Redis 5 и Kafka KRaft проверены прежние сценарии. StepVerifier и WebClient проверили Mono, Flux и HTTP 404. На этом шаге добавлен реактивный каталог.

Ветки с суффиксами `student-1` и `student-2` разделяют изменения по модулям каталога и покупок. Итог каждой лабораторной сохранён в ветке `lab-0N`.
