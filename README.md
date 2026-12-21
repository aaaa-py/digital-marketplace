# Digital Marketplace · Маркетплейс цифровых товаров

Вариант № 17 · Лабораторная работа № 1 · Ветка `lab-01`

Цель — освоить REST, DTO и разделение ответственности в Spring Boot.

[ЛР 1](docs/lab-01.md) · [Postman](postman/digital-marketplace.postman_collection.json) · [Swagger UI](http://localhost:8080/swagger-ui/index.html) · [OpenAPI](http://localhost:8080/v3/api-docs)

## Быстрый старт

Нужен JDK 21. Проверьте `java -version` и JAVA_HOME. Maven 3.9.12 загрузит Wrapper. В Windows PowerShell заменяйте `./mvnw` на `.\mvnw.cmd`.
Хранилище находится в памяти одного процесса. При перезапуске исходные примеры восстанавливаются.

```sh
./mvnw clean verify
./mvnw spring-boot:run
```

## Устройство приложения

Java 21, Spring Boot 3.5, Spring MVC, Jakarta Validation, springdoc OpenAPI. В контроллерах проверяются DTO и параметры. Сервисы принимают решения, репозитории работают с данными. Ошибки обрабатывает `ApiExceptionHandler`. Все зависимости передаются через конструкторы.

- Каталог хранит карточку `DigitalProduct` с ценой BigDecimal и версией, а также файлы `ProductFile`. Публичны только метаданные. Демонстрационные URL на example.org условны.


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



Ошибки валидации и неизвестные поля дают 400, отсутствующие объекты — 404. Подробности в поле detail.

## Демонстрация

В новой базе первый товар — книга с файлом. Подставляйте фактические ID из ответов. Команды для Bash или Git Bash.

```sh
api=http://localhost:8080/api
curl "$api/products"
curl "$api/products/1/files"
curl -H 'Content-Type: application/json' -d '{"name":"Beat","description":"Drum loop","category":"Music","price":120.50,"version":"1.0"}' "$api/products"

```

В Postman импортируйте коллекцию и выполните её по порядку через Collection Runner. Скрипты сохранят ID из ответов.

## Проверка

Локально на JDK 21 команда Maven Wrapper `clean verify` собрала JAR. Пройдено тестов — 4, без пропусков. JUnit 5 и MockMvc проверяют HTTP-контракты, ошибки и Swagger. StartupTest поднимает приложение на случайном порту и читает каталог по HTTP.

Ветки с суффиксами `student-1` и `student-2` разделяют изменения по модулям каталога и покупок. Итог каждой лабораторной сохранён в ветке `lab-0N`.
