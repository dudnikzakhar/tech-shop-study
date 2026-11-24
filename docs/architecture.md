# Архітектура та діаграми вебсистеми PCSTORE (п. Д.2, Д.3)

## 1. Архетип та розподіл шарів (Design View)

Система реалізована як **модульний серверний вебзастосунок** (Spring Boot 4 + Thymeleaf) з інтерактивним клієнтським модулем кошика (`cart.js` + JSON API `/api/cart/**`).

```mermaid
flowchart TD
    UI["Подання (Thymeleaf + cart.js + Controllers + DTO)"] --> SVC["Прикладний шар (CatalogService, CartService, OrderService, AdminProductService, PromoCodeService)"]
    SVC --> DOM["Предметні правила (Product, Order, OrderItem, PromoCode, OrderStatus)"]
    SVC --> REPO["Інфраструктурні адаптери (Spring Data JPA Repositories)"]
    REPO --> DB[("PostgreSQL 16 / H2 dev + Flyway")]
```

## 2. ER-модель даних (Data View)

```mermaid
erDiagram
    USERS ||--o{ ORDERS : places
    CATEGORIES ||--o{ PRODUCTS : contains
    MANUFACTURERS ||--o{ PRODUCTS : produces
    PRODUCTS ||--o{ PRODUCT_SPECIFICATIONS : has
    ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : referenced_in

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password_hash
        varchar role
        timestamp created_at
    }
    CATEGORIES {
        bigint id PK
        varchar name UK
        varchar slug UK
        varchar description
    }
    MANUFACTURERS {
        bigint id PK
        varchar name UK
    }
    PRODUCTS {
        bigint id PK
        varchar name
        varchar model
        bigint category_id FK
        bigint manufacturer_id FK
        numeric price
        numeric old_price
        int stock_quantity
        boolean active
        boolean featured
        bigint version
    }
    PRODUCT_SPECIFICATIONS {
        bigint product_id PK,FK
        varchar spec_name PK
        varchar spec_value
    }
    PROMO_CODES {
        bigint id PK
        varchar code UK
        varchar discount_type
        numeric discount_value
        numeric min_order_amount
        int max_uses
        int used_count
        timestamp expires_at
        boolean active
        bigint version
    }
    ORDERS {
        bigint id PK
        varchar order_number UK
        varchar idempotency_key UK
        bigint user_id FK
        varchar status
        varchar payment_status
        numeric subtotal_amount
        numeric discount_amount
        numeric total_amount
        varchar promo_code
        timestamp created_at
    }
    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name_snapshot
        int quantity
        numeric unit_price
        numeric line_total
    }
```

## 3. Діаграма послідовності: оформлення замовлення та конкуренція за останню одиницю (Process View)

```mermaid
sequenceDiagram
    participant Browser as Браузер (Покупець)
    participant Ctrl as OrderController
    participant Svc as OrderService
    participant DB as PostgreSQL (Inno/MVCC)

    Browser->>Ctrl: POST /checkout (idempotencyKey, адреса, CSRF)
    Ctrl->>Ctrl: Перевірка сесії, CSRF та валідація DTO
    Ctrl->>Svc: placeOrder(userId, request, cartEntries, promoCode)
    Svc->>DB: BEGIN TRANSACTION
    Svc->>DB: SELECT order WHERE idempotency_key = ?
    alt Повторний запит (дублікат)
        DB-->>Svc: Існуюче замовлення
        Svc-->>Ctrl: Повернути існуючий OrderDetailDto
        Ctrl-->>Browser: 302 Redirect /orders/{id}
    else Нове оформлення
        Svc->>DB: SELECT * FROM products WHERE id IN (...) ORDER BY id FOR UPDATE
        alt Ціна змінилася (і confirmPriceChange = false)
            Svc->>DB: ROLLBACK
            Svc-->>Ctrl: PriceChangedException (409)
            Ctrl-->>Browser: Форма з попередженням та оновленими цінами
        else Недостатньо залишку (гонка за останню одиницю)
            Svc->>DB: ROLLBACK
            Svc-->>Ctrl: OutOfStockException (409)
            Ctrl-->>Browser: Повідомлення про нестачу товару
        else Усі перевірки пройдено
            Svc->>DB: UPDATE products SET stock_quantity = stock_quantity - qty
            Svc->>DB: INSERT INTO orders + order_items (фіксація unit_price)
            Svc->>DB: COMMIT
            Svc-->>Ctrl: OrderDetailDto
            Ctrl-->>Browser: 302 Redirect /orders/{id} (успіх)
        end
    end
```

## 4. Діаграма станів замовлення

```mermaid
stateDiagram-v2
    [*] --> NEW : Оформлення (списання залишку)
    NEW --> CONFIRMED : Адмін підтвердив
    NEW --> CANCELLED : Скасування (покупець/адмін, повернення залишку)
    CONFIRMED --> SHIPPED : Адмін відправив
    CONFIRMED --> CANCELLED : Скасування (покупець/адмін, повернення залишку)
    SHIPPED --> COMPLETED : Адмін завершив
    COMPLETED --> [*]
    CANCELLED --> [*]
```
