# ЛР 5. Реактивный каталог и уведомления

## Граница блокирующего кода

Один сервер Spring MVC обслуживает обычные и реактивные маршруты. Адаптер Spring MVC поддерживает возвращаемые Mono и Flux. Класс NotificationClient использует WebClient из Spring WebFlux для подписки на события по HTTP. Это гибридная модель.

Метод ReactiveCatalog.get возвращает Mono с одной карточкой или ошибкой. Вызов CatalogService начинается при подписке благодаря fromCallable. Оператор subscribeOn переносит работу на boundedElastic, поэтому JDBC и синхронный клиент Redis не блокируют поток обработки событий Reactor. Метод list получает список целиком и разворачивает его в Flux через flatMapMany. Это не построчное реактивное чтение из PostgreSQL. При большом каталоге понадобились бы страницы или реактивный драйвер.

```sh
curl http://localhost:8080/api/reactive/products/1
curl -N -H 'Accept: application/x-ndjson' http://localhost:8080/api/reactive/products
./mvnw -Dtest=ReactiveCatalogTest test
```

По умолчанию клиент получает JSON-массив, с application/x-ndjson — отдельную строку на товар. Тест с StepVerifier проверяет ленивое выполнение и запрос элемента по требованию. WebClient читает NDJSON по HTTP и проверяет обработку отсутствующего товара.

## Как приходит уведомление

После успешной обработки сообщения Kafka сервис публикует внутреннее событие. Метод с TransactionalEventListener получает его после commit. Откат, повтор чека или уже учтённая продажа не создают новое уведомление. Обе группы Kafka могут завершать работу одновременно, поэтому запись в Sinks.Many синхронизирована.

```mermaid
flowchart LR
    K[Kafka] --> G[GrantService]
    G --> DB[(PostgreSQL)]
    DB -->|После commit| N[NotificationService]
    N --> S[Sinks.Many]
    S --> F[Фильтр по клиенту и типу]
    F --> P[Поток покупок]
    F --> A[Поток прав]
    P --> C[WebClient или curl]
    A --> C
```

Это горячий поток. Подписчик получает только новые события своего клиента. В SSE есть комментарий connected при открытии и keep-alive каждые 15 секунд. При отключении, слишком медленном чтении или перезапуске уведомления могут быть потеряны. По таймауту сеанса (30 минут) откройте подписку заново. Историю и фактические права всегда можно запросить через REST. Здесь предполагается один экземпляр приложения. Передача customerId в URL подходит для демонстрации, но не заменяет вход в систему.

## Проверка в трёх терминалах

На чистой базе есть клиент 1 и товар 1. Если они уже использованы, выберите новую пару. Сначала откройте обе подписки в отдельных окнах и дождитесь connected. В PowerShell используйте curl.exe.

```sh
curl -N 'http://localhost:8080/api/events/purchases?customerId=1'
```

```sh
curl -N 'http://localhost:8080/api/events/access?customerId=1'
```

В третьем окне отправьте покупку.

```sh
curl -H 'Content-Type: application/json' -d '{"customerId":1,"productId":1}' http://localhost:8080/api/purchases
curl http://localhost:8080/api/customers/1/access/1/files
```

Дождитесь AccessGranted перед запросом файла. В двух терминалах должны появиться ProductPurchased и AccessGranted с одним purchaseId и разными eventId. Остановите подписки сочетанием Ctrl+C.

В Postman ручные подписки по умолчанию пропускаются. Выполните запросы до покупки, установите переменную коллекции listen в true и отправьте запросы из папки «Уведомления вручную» в других вкладках. После покупки остановите потоки и верните listen в false.

NotificationTest открывает два настоящих HTTP-потока через WebClient и проверяет их с помощью StepVerifier. В отдельном тесте события другого клиента, другого типа и отменённой транзакции отфильтровываются.
