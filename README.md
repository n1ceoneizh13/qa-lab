# Sweet Shop 🍬

[![CI](https://github.com/n1ceoneizh13/qa-lab/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/n1ceoneizh13/qa-lab/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)
![License](https://img.shields.io/badge/license-MIT-blue)

Учебный, но полностью рабочий интернет-магазин конфет: авторизация, витрина из пяти
батончиков, корзина, оплата картой с проверкой баланса, история и отмена заказов,
админ-панель и REST API. Проект собран как портфолио для QA-инженера: здесь есть
миграции, профили, интеграционные и конкурентные тесты, метрики, Docker и Kubernetes.

## Что умеет

- 🔐 **Авторизация**: форма входа, регистрация с демо-картой на 1000 ₽, роли `USER`/`ADMIN`,
  BCrypt, блокировка логина после 5 неудачных попыток на 15 минут.
- 🍫 **Витрина**: Snickers, Bounty, Twix, Milky Way, Kinder — по 10 штук на складе.
- 🛒 **Корзина**: добавление, изменение количества, удаление, очистка, счётчик в шапке.
- 💳 **Оплата**: карты из БД с разными балансами, списание, проверка остатков и средств,
  идемпотентность по ключу (повторная отправка формы не создаёт второй заказ).
- ↩️ **Отмена заказа**: возврат денег на карту и остатков на склад в одной транзакции.
- 🧾 **Заказы**: история и детали заказа со снимком цен.
- 🛠 **Админка** `/admin`: цена и остаток товара, пополнение карт, пользователи, все заказы.
- 🔌 **REST API**: товары, корзина, карты, оплата, заказы; ошибки в формате
  `ProblemDetail` (RFC 7807), OpenAPI/Swagger.
- ✅ **Тесты**: 21 тест — MockMvc, сервисные тесты, конкурентная оплата, HTTP-контракт
  через RestAssured; JaCoCo-отчёт в CI.
- 🐳 **Docker**: multi-stage `Dockerfile` и `docker-compose.yml` с PostgreSQL.
- ☸️ **Kubernetes**: манифесты и пошаговый урок в [docs/KUBERNETES.md](docs/KUBERNETES.md).

## Стек

| Слой | Технологии |
|---|---|
| Язык и сборка | Java 21, Gradle 8.14 (Kotlin DSL) |
| Приложение | Spring Boot 3.5, Spring MVC, Thymeleaf, Data JPA, Security, Validation, Actuator |
| Хранение | H2 (file, dev), PostgreSQL (prod), Flyway, Hibernate `ddl-auto=validate` |
| Документация API | springdoc-openapi, Swagger UI |
| Наблюдаемость | Actuator, Micrometer + Prometheus, `X-Request-Id` в логах |
| Тесты | JUnit 5, AssertJ, MockMvc, Spring Security Test, RestAssured, JaCoCo |
| Инфраструктура | Docker, Docker Compose, Kubernetes, GitHub Actions, Dependabot |

## Быстрый старт

Нужен JDK 21.

```powershell
.\gradlew.bat bootRun
```

Откройте http://localhost:8080 — попадёте на витрину.

| Что | Адрес |
|---|---|
| Витрина | http://localhost:8080/products |
| Вход | http://localhost:8080/login |
| Админка | http://localhost:8080/admin (только `admin`) |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| H2 Console | http://localhost:8080/h2-console (только dev) |
| Health | http://localhost:8080/actuator/health |

### Демо-аккаунты

| Логин | Пароль | Карты |
|---|---|---|
| `demo` | `demo123` | MIR •••• 4417 — 1500 ₽, VISA •••• 9082 — 42.50 ₽, MASTERCARD •••• 7731 — 5000 ₽ |
| `admin` | `admin123` | MIR •••• 1000 — 10000 ₽ |

Карта VISA нужна, чтобы проверить сценарий «недостаточно средств».
Балансы и остатки меняются после покупок. Сброс демо-данных: остановить приложение,
удалить `data/` и запустить снова.

## Профили и конфигурация

| Профиль | База | Демо-данные | H2 Console | Когда используется |
|---|---|---|---|---|
| `dev` (по умолчанию) | H2 file `./data/sweet-shop` | да | да | локальная разработка |
| `test` | H2 in-memory | да | нет | тесты |
| `prod` | PostgreSQL из `DB_*` | нет | нет | Docker/K8s |

`prod` читает переменные окружения:

```powershell
$env:SPRING_PROFILES_ACTIVE = "prod"
$env:DB_URL = "jdbc:postgresql://localhost:5432/sweetshop"
$env:DB_USERNAME = "sweetshop"
$env:DB_PASSWORD = "secret"
.\gradlew.bat bootRun
```

Схему создаёт Flyway (`src/main/resources/db/migration`), Hibernate только проверяет
её (`ddl-auto=validate`). Пароли и ключи в конфиг не коммитятся.

## Docker

```powershell
docker compose up --build
```

Поднимаются PostgreSQL и приложение на http://localhost:8080. Пароль БД можно
переопределить через `.env` (образец — `.env.example`). Остановить и удалить данные:

```powershell
docker compose down -v
```

Собрать образ отдельно:

```powershell
docker build -t sweet-shop:1.0.0 .
docker run --rm -p 8080:8080 `
  -e DB_URL=jdbc:postgresql://host.docker.internal:5432/sweetshop `
  -e DB_USERNAME=sweetshop -e DB_PASSWORD=secret `
  sweet-shop:1.0.0
```

## Kubernetes

Манифесты лежат в [`k8s/`](k8s/), порядок применения и разбор каждого объекта —
в [docs/KUBERNETES.md](docs/KUBERNETES.md). Кратко:

```powershell
docker build -t sweet-shop:1.0.0 .
kubectl apply -f k8s/
kubectl -n sweetshop rollout status deploy/sweet-shop
kubectl -n sweetshop port-forward svc/sweet-shop 8080:80
```

## Как проходит оплата

1. Пользователь добавляет товары — позиции хранятся в `cart_items`.
2. На странице оплаты выбирает карту; карты и балансы приходят из БД.
3. `CheckoutService` в одной транзакции блокирует корзину, карту и товары
   (`PESSIMISTIC_WRITE`) в фиксированном порядке, проверяет остатки и баланс,
   списывает деньги, уменьшает склад, создаёт заказ со снимком цен и очищает корзину.
4. Повтор с тем же `Idempotency-Key` возвращает существующий заказ и не списывает
   деньги второй раз.
5. Отмена (`OrderService.cancel`) возвращает деньги и остатки; повторная отмена — `409`.

Порядок блокировок «корзина → карта → товары» исключает взаимные блокировки,
а строчка пользователя сериализует изменения корзины (см. `ConcurrentCheckoutTest`).

## REST API

Подробные примеры — в [docs/API.md](docs/API.md). Коллекция Postman —
[`postman/sweet-shop.postman_collection.json`](postman/sweet-shop.postman_collection.json).

```powershell
curl.exe http://localhost:8080/api/products
curl.exe -u demo:demo123 http://localhost:8080/api/cart
curl.exe -u demo:demo123 -H "Content-Type: application/json" `
  -d "{\"productId\":1,\"quantity\":2}" http://localhost:8080/api/cart/items
curl.exe -u demo:demo123 -H "Content-Type: application/json" `
  -H "Idempotency-Key: order-1" -d "{\"cardId\":1}" http://localhost:8080/api/checkout
```

| Метод | Путь | Доступ |
|---|---|---|
| `GET` | `/api/products`, `/api/products/{id}` | публично |
| `GET` | `/api/cart` | Basic |
| `POST` | `/api/cart/items` | Basic |
| `PUT` | `/api/cart/items/{id}` | Basic |
| `DELETE` | `/api/cart/items/{id}` | Basic |
| `GET` | `/api/cards` | Basic |
| `POST` | `/api/checkout` | Basic |
| `GET` | `/api/orders`, `/api/orders/{id}` | Basic |
| `POST` | `/api/orders/{id}/cancel` | Basic |

API stateless: сессионная cookie его не аутентифицирует, только HTTP Basic.
Неавторизованный запрос получает `401` с `WWW-Authenticate` и телом `ProblemDetail`.

## Структура

```
src/main/java/dev/sweetshop/
├── api/          REST-контроллеры, модели, ProblemDetail
├── card/         карты и балансы
├── cart/         корзина, CartSummary
├── config/       безопасность, OpenAPI, RequestId, демо-данные
├── order/        заказы, оплата, отмена
├── product/      товары
├── user/         аккаунты, UserDetails, регистрация, lockout
└── web/          MVC-страницы (Thymeleaf), админка, обработка ошибок
src/main/resources/db/migration/   Flyway-миграции
src/test/java/dev/sweetshop/       тесты
k8s/                               Kubernetes-манифесты
docs/                              API, roadmap, план тестирования, урок по K8s
```

Пакеты сгруппированы **по фичам**, а не по слоям.

## Тесты и качество

```powershell
.\gradlew.bat test     # тесты + JaCoCo
.\gradlew.bat build    # то же, что в CI
```

или `test.cmd` (включает UTF-8 для читаемых русских логов).

Покрыто: публичный доступ, редирект на вход, CSRF, успешная оплата, нехватка средств
и остатков, чужая карта, идемпотентность, отмена с возвратом, 404 вместо 500,
админ-доступ, валидация API и два параллельных checkout. Отчёт:
`build/reports/jacoco/test/html/index.html`.

Материалы для QA-портфолио: [план тестирования](docs/qa/test-plan.md),
[чек-лист](docs/qa/checklist.md), [история дефектов](docs/qa/bug-reports.md).

## Схема БД

| Таблица | Назначение |
|---|---|
| `users` | аккаунты, BCrypt-хеши, роли |
| `products` | название, описание, цена, остаток, эмодзи, цвет, `version` |
| `cards` | владелец, бренд, последние 4 цифры, баланс, `version` |
| `cart_items` | пользователь + товар + количество, уникальная пара, `version` |
| `orders` | пользователь, дата, сумма, статус, карта, `idempotency_key` |
| `order_items` | снимок позиций заказа: название, цена, количество |

## Заметки

- Платежи имитируются: реального эквайринга нет, карты — записи в БД.
- Для продакшена добавьте HTTPS, внешний identity provider (OIDC), вынесите секреты
  в vault, включите резервное копирование PostgreSQL и ограничьте actuator.
- `spring.jpa.open-in-view=false`, поэтому ленивые коллекции загружаются запросами
  с `join fetch` там, где они нужны шаблонам.
- План развития — в [docs/ROADMAP.md](docs/ROADMAP.md).
