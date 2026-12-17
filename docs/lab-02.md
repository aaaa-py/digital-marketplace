# ЛР 2. PostgreSQL и границы транзакции

Flyway при старте применяет SQL из src/main/resources/db/migration. Hibernate проверяет соответствие модели схеме и не создаёт таблицы. Изменения опубликованной миграции меняют контрольную сумму, поэтому новые изменения оформляются следующим номером.

## Каталог

У товара много файлов, каждый файл ссылается на один товар. Внешний ключ с ON DELETE CASCADE удаляет метаданные вместе с непроданным товаром. Пара product_id и file_name уникальна. Запрос повторного добавления файла возвращает 409.

Тесты запускают приложение на случайном порту с отдельной схемой test_... в PostgreSQL. Используйте локальную учебную базу с правом создания схем. Схемы остаются в ней для анализа после теста.

## Схема и покупка

```mermaid
erDiagram
    DIGITAL_PRODUCTS ||--o{ PRODUCT_FILES : contains
    DIGITAL_PRODUCTS ||--o{ PURCHASES : sold
    CUSTOMERS ||--o{ PURCHASES : buys
    PURCHASES ||--o| PRODUCT_ACCESSES : grants
    CUSTOMERS ||--o{ PRODUCT_ACCESSES : owns
    DIGITAL_PRODUCTS ||--o{ PRODUCT_ACCESSES : unlocks
    PURCHASES {
        bigint id PK
        bigint customer_id FK
        bigint product_id FK
        numeric price
        timestamptz purchase_date
        varchar status
    }
    PRODUCT_ACCESSES {
        bigint id PK
        bigint purchase_id FK
        bigint customer_id FK
        bigint product_id FK
        timestamptz granted_at
    }
```

В PurchaseService.buy граница транзакции охватывает проверку клиента, захват блокировки товара, проверку дубля и две вставки. Блокировка строки действует до завершения транзакции. Поэтому конкурирующая смена цены, покупка или удаление того же товара ждут. Для разных товаров блокировки независимы.

Цена чека хранится отдельно от текущей цены каталога. Для статуса COMPLETED разрешена одна покупка на пару клиент–товар. Других статусов в этой модели нет. Составной внешний ключ гарантирует совпадение клиента и товара с чеком. Индексы ускоряют сортировку истории и проверку существования покупок.

## Эксперимент с откатом

TransactionTest временно вводит ограничение CHECK, при котором выдача доступа тестовому клиенту невозможна. Первая вставка в purchases уже отправлена базе. Вторая нарушает ограничение. После выхода с ошибкой тест видит ноль чеков и ноль прав. В finally он снимает ограничение, после чего та же покупка проходит. Второй сценарий пробует обойти сервис прямым SQL и получает нарушение уникальности.

```sh
./mvnw -Dtest=TransactionTest test
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "SELECT id, price, status FROM purchases"'
```
