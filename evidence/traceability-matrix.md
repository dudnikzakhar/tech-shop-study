# Матриця простежуваності вимог та протокол перевірок (Додаток Е)

Останній автоматизований прогін: `.\mvnw.cmd clean test` (JDK 17.0.2, Maven 3.9.9, H2 у режимі PostgreSQL + Flyway, JaCoCo 0.8.12) — **18 пройдено, 0 помилок, 1 пропущено** (`PostgresMigrationIntegrationTest` потребує запущеного Docker).
Звіт покриття коду: `target/site/jacoco/index.html`.

| Код вимоги | Опис вимоги | Модуль реалізації | Тест-кейс / перевірка | Статус |
|---|---|---|---|---|
| `FR-01` | Перегляд каталогу, пошук, фільтрація за категорією/виробником/ціною/наявністю, пагінація | `CatalogController`, `CatalogService` | `OrderFlowAndSecurityIntegrationTest#publicCatalogLoadsAndFiltersWork` | Пройдено |
| `FR-02` | Перегляд картки товару з характеристиками (`product_specifications`) та залишком | `CatalogController`, `product.html` | Ручна перевірка інтерфейсу | Не виконано (ручний прогін) |
| `FR-03` | Додавання/зміна/видалення позицій у кошику без перезавантаження сторінки | `CartController`, `CartService`, `cart.js` | `OrderFlowAndSecurityIntegrationTest#cartApiRejectsNegativeQuantityAndUpdatesWithoutReload` | Пройдено |
| `FR-04` | Відмова для від'ємної/нульової кількості товару | `CartController`, `OrderService` | `OrderServiceUnitTest#rejectsNegativeOrZeroQuantity`, інтеграційний тест API | Пройдено |
| `FR-05` | Виявлення зміни ціни після додавання в кошик (`409 PRICE_CHANGED`) | `OrderService`, `OrderController` | `OrderFlowAndSecurityIntegrationTest#priceChangedBetweenCartAndCheckoutTriggersConflictThenSucceedsOnConfirm` | Пройдено |
| `FR-06` | Фіксація ціни за одиницю (`unit_price`) в історичних замовленнях | `OrderItem`, `OrderService` | `OrderServiceUnitTest#preservesUnitPriceSnapshotWhenProductPriceChangesLater` | Пройдено |
| `FR-07` | Захист від повторного надсилання замовлення (`idempotency_key`) | `OrderService`, `Order` | `OrderServiceUnitTest#idempotentReplayReturnsExistingOrderWithoutReprocessing` | Пройдено |
| `FR-08` | Конкуренція за останню одиницю товару (`PESSIMISTIC_WRITE` + `CHECK >= 0`) | `ProductRepository`, `OrderService` | `OrderFlowAndSecurityIntegrationTest#concurrentCheckoutForLastUnitAllowsOnlyOneWinner` | Пройдено |
| `FR-09` | Скасування замовлення (`NEW`/`CONFIRMED`) з поверненням залишку на склад | `OrderService`, `OrderStatus` | `OrderServiceUnitTest#cancellingOrderRestoresStockAndRefundsSimulatedPayment` | Пройдено |
| `FR-10` | Застосування промокодів (відсоток/фікс, мін. сума, термін, ліміт) | `PromoCodeService`, `PromoCode` | `PromoCodeUnitTest` (5 тестів) + API-тест `EXPIRED20` | Пройдено |
| `FR-11` | Навчальний симулятор оплати без карткових реквізитів | `OrderController`, `OrderService` | Ручна перевірка на `/orders/{id}` | Не виконано (ручний прогін) |
| `FR-12` | Адміністрування товарів (CRUD, архівування, `@Version`) та статусів замовлень | `AdminProductController`, `AdminProductService` | `OrderFlowAndSecurityIntegrationTest#roleAccessControlBlocksClientFromAdminAndOtherUsersOrders` | Пройдено |
| `NFR-SEC-01` | Ізоляція чужих замовлень (`403`) та захист `/admin/**`, Argon2id, 15+ символів | `SecurityConfig`, `OrderService`, `RegisterRequestDto` | `OrderFlowAndSecurityIntegrationTest#roleAccessControlBlocksClientFromAdminAndOtherUsersOrders` | Пройдено |
| `NFR-DATA-PG` | Відтворення міграцій Flyway у реальному PostgreSQL 16 (Testcontainers) | `V1__init_schema.sql`, `V2__seed_catalog.sql` | `PostgresMigrationIntegrationTest` | Пропущено (Docker не запущено) |
| `NFR-UI-01` | Адаптивність на 360 / 768 / 1280 px і доступність з клавіатури (WCAG 2.2) | `styles.css`, `layout.html` | Ручний прохід у DevTools | Не виконано (ручний прогін) |
| `NFR-PERF-01` | Навантажувальний прогін каталогу (`p95 <= 800 мс`, помилки `< 1%`) | `evidence/k6-catalog-load-test.js` | Локальний прогін `k6` | Не виконано (потрібен запущений стенд) |
