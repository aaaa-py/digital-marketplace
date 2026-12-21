# ЛР 1. Каталог

```mermaid
flowchart LR
    Client --> ProductController --> CatalogService --> ProductRepository
```

Репозиторий хранит неизменяемые записи в потокобезопасных картах. Блокировка в сервисе защищает одновременные изменения товара и файлов. FileMetadata исключает fileUrl из публичных ответов.
