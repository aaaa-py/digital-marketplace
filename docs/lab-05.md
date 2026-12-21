# ЛР 5. Реактивный каталог и уведомления

## Граница блокирующего кода

Один сервер Spring MVC обслуживает обычные и реактивные маршруты. Адаптер Spring MVC поддерживает возвращаемые Mono и Flux. Spring WebFlux используется в приложении для реактивного HTTP-клиента WebClient в проверках. Это гибридная модель.

Метод ReactiveCatalog.get возвращает Mono с одной карточкой или ошибкой. Вызов CatalogService начинается при подписке благодаря fromCallable. Оператор subscribeOn переносит работу на boundedElastic, поэтому JDBC и синхронный клиент Redis не блокируют поток обработки событий Reactor. Метод list получает список целиком и разворачивает его в Flux через flatMapMany. Это не построчное реактивное чтение из PostgreSQL. При большом каталоге понадобились бы страницы или реактивный драйвер.

```sh
curl http://localhost:8080/api/reactive/products/1
curl -N -H 'Accept: application/x-ndjson' http://localhost:8080/api/reactive/products
./mvnw -Dtest=ReactiveCatalogTest test
```

По умолчанию клиент получает JSON-массив, с application/x-ndjson — отдельную строку на товар. Тест с StepVerifier проверяет ленивое выполнение и запрос элемента по требованию. WebClient читает NDJSON по HTTP и проверяет обработку отсутствующего товара.
