# ЛР 4. События Kafka

## Как не потерять покупку

В одной транзакции сервис сохраняет чек и задание в event_outbox. Отдельный планировщик читает только зафиксированные задания и отправляет JSON. Ключ — строковое представление purchaseId. OutboxPublisher ждёт подтверждения брокера и лишь затем заполняет published_at. Сетевой вызов происходит вне транзакции покупки. При сбое задание остаётся в PostgreSQL и снова доступно через 5 секунд.

Доставка допускает повторы. Например, процесс может завершиться между подтверждением Kafka и обновлением published_at. Повторная отправка сохраняет eventId. Транзакция базы сама по себе не делает публикацию в Kafka атомарной.

Пример сообщения из product-purchased

```json
{
  "eventId": "98a359a1-0fc7-4944-b2d2-11c45875c368",
  "purchaseId": 12,
  "customerId": 3,
  "productId": 5,
  "timestamp": "2026-01-05T09:30:10Z",
  "eventType": "ProductPurchased"
}
```

В Compose используется один локальный брокер KRaft. PublicationTest читает сообщение из встроенного тестового брокера Kafka и проверяет JSON и состояние outbox. Брокер для тестов получает случайный порт.

## От покупки до статистики

```mermaid
sequenceDiagram
    participant C as Клиент
    participant P as PurchaseService
    participant DB as PostgreSQL
    participant O as OutboxPublisher
    participant K as Kafka
    participant G as GrantService
    C->>P: POST /api/purchases
    P->>DB: Транзакция 1. Чек и ProductPurchased
    P-->>C: 201 COMPLETED
    O->>DB: Чтение outbox
    O->>K: product-purchased
    K->>G: Группа marketplace-access
    G->>DB: Транзакция 2. Право и AccessGranted
    G->>G: Удаление ключа access в Redis
    O->>K: access-granted
    K->>G: Группа marketplace-catalog
    G->>DB: Уникальная запись для статистики
    C->>P: GET /api/customers/1/access/1/files
    P->>DB: Проверка права
    P-->>C: 200 и ссылки
```

Ответ 201 подтверждает регистрацию оплаты. До появления права на запрос ссылок приходит 403. Повторяйте GET списка прав с небольшой паузой. Второй POST покупки вернёт 409. В Postman предусмотрено до 40 проверок с интервалом 500 мс.

## Повторы и ошибки

- Обработчик проверяет тип и сверяет данные с исходящей записью. При выдаче он блокирует чек, проверяет статус, покупателя и товар. Существующее право делает повтор безопасным. Ограничения в базе защищают даже при конкурентной обработке.
- Право и задание AccessGranted записываются одной транзакцией. При ошибке её можно повторить. Тест отката в этой версии запрещает первую запись outbox и проверяет отсутствие чека.
- Вторая группа записывает одну строку на purchase_id. Статистика видна через SQL-представление catalog_statistics. ConsumerTest повторно отправляет оба события и ждёт подтверждения смещений Kafka перед проверкой числа записей.
- Для повторяемых ошибок обработчика настроены три повторные попытки с паузой 1 с. Необработанные записи направляются в одноимённый топик с суффиксом .DLT. После устранения причины можно повторить исходное сообщение. Неподтверждённые записи outbox не удаляются. Для учебного запуска достаточно одного экземпляра планировщика. В промышленной системе нужны политика очистки и распределение заданий.

Для демонстрации остановите Kafka после запуска приложения, оформите покупку и проверьте очередь. Затем верните брокер и проверьте список прав.

```sh
docker compose stop kafka
# Оформите покупку через Swagger UI
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT event_type,purchase_id,published_at FROM event_outbox ORDER BY created_at"'
docker compose start kafka
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT * FROM catalog_statistics"'
```
