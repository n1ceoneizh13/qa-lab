# Sweet Shop 🍬

[![CI](https://github.com/n1ceoneizh13/qa-lab/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/n1ceoneizh13/qa-lab/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-brightgreen)

Небольшой, но полностью рабочий интернет-магазин конфет: авторизация, витрина из пяти
батончиков, корзина с изменением количества, оплата картой с проверкой баланса и история заказов.

Данные хранятся в H2 (файл `./data/sweet-shop`), страницы рендерятся Thymeleaf, поверх того же
приложения работает REST API с Basic-аутентификацией.

## Возможности

- 🔐 **Авторизация**: форма входа, регистрация с автоматической демо-картой на 1000 ₽,
  роли `USER`/`ADMIN`, пароли — BCrypt.
- 🍫 **Витрина**: Snickers, Bounty, Twix, Milky Way, Kinder — по 10 штук на складе.
- 🛒 **Корзина**: добавление, изменение количества, удаление, очистка, счётчик в шапке.
- 💳 **Оплата**: карты из БД с разными балансами, списание, проверка остатков и средств.
- 🧾 **Заказы**: история покупок и детали заказа (позиции, сумма, карта, дата).
- 🔌 **REST API**: товары, корзина, карты, оформление заказа.
- ✅ **Тесты**: 9 тестов — страницы, безопасность и бизнес-логика оплаты.

## Стек

| Слой | Технологии |
|---|---|
| Язык и сборка | Java 21, Gradle 8.14 (Kotlin DSL) |
| Приложение | Spring Boot 3.5, Spring MVC, Thymeleaf, Spring Data JPA, Security, Validation, Actuator |
| Хранение | H2 (file mode), Hibernate `ddl-auto=update` |
| Тесты | JUnit 5, AssertJ, MockMvc, Spring Security Test |
| CI | GitHub Actions |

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
| H2 Console | http://localhost:8080/h2-console (JDBC: `jdbc:h2:file:./data/sweet-shop`, user `sa`, пароль пустой) |
| Health | http://localhost:8080/actuator/health |

### Демо-аккаунты

| Логин | Пароль | Карты |
|---|---|---|
| `demo` | `demo123` | MIR •••• 4417 — 1500 ₽, VISA •••• 9082 — 42.50 ₽, MASTERCARD •••• 7731 — 5000 ₽ |
| `admin` | `admin123` | MIR •••• 1000 — 10000 ₽ |

Карта VISA нужна, чтобы проверить сценарий «недостаточно средств».

Балансы и остатки меняются после покупок. Сбросить демо-данные: остановить приложение,
удалить папку `data/` и запустить снова.

## Как проходит оплата

1. Пользователь добавляет товары в корзину — позиции хранятся в таблице `cart_items`.
2. На странице оплаты выбирает карту; карты и балансы приходят из БД.
3. `CheckoutService` в одной транзакции: проверяет баланс, блокирует карту и товары
   (`PESSIMISTIC_WRITE`), проверяет остатки, списывает деньги, уменьшает склад,
   создаёт заказ со снимком цен и очищает корзину.
4. При нехватке средств или остатка — понятная ошибка, деньги и склад не меняются.

## REST API

Подробные примеры — в [docs/API.md](docs/API.md). Кратко:

```powershell
curl.exe -u demo:demo123 http://localhost:8080/api/products
curl.exe -u demo:demo123 -H "Content-Type: application/json" -d "{\"productId\":1,\"quantity\":2}" http://localhost:8080/api/cart/items
curl.exe -u demo:demo123 -H "Content-Type: application/json" -d "{\"cardId\":1}" http://localhost:8080/api/checkout
```

| Метод | Путь | Доступ |
|---|---|---|
| `GET` | `/api/products`, `/api/products/{id}` | публично |
| `GET` | `/api/cart` | авторизация |
| `POST` | `/api/cart/items` | авторизация |
| `PUT` | `/api/cart/items/{id}` | авторизация |
| `DELETE` | `/api/cart/items/{id}` | авторизация |
| `GET` | `/api/cards` | авторизация |
| `POST` | `/api/checkout` | авторизация |
| `GET` | `/api/orders`, `/api/orders/{id}` | авторизация |

## Структура

```
src/main/java/dev/sweetshop/
├── api/          REST-контроллеры, модели ответов, ProblemDetail
├── card/         карты и балансы
├── cart/         корзина
├── config/       безопасность и демо-данные
├── order/        заказы и оплата
├── product/      товары
├── user/         аккаунты и UserDetailsService
└── web/          MVC-страницы (Thymeleaf)
src/main/resources/templates/   страницы и фрагменты
src/main/resources/static/css/  стили
src/test/java/dev/sweetshop/    тесты
```

Пакеты сгруппированы **по фичам**, а не по слоям.

## Тесты

```powershell
.\gradlew.bat test
```

или `test.cmd` (включает UTF-8 для читаемых русских логов).

Покрыто: публичный доступ к витрине и API, редирект на вход, успешная оплата
(списание, склад, очистка корзины), нехватка средств, нехватка остатков,
попытка оплатить чужой картой.

## Схема БД

| Таблица | Назначение |
|---|---|
| `users` | аккаунты, BCrypt-хеши, роли |
| `products` | название, описание, цена, остаток, эмодзи, цвет |
| `cards` | владелец, бренд, последние 4 цифры, баланс |
| `cart_items` | пользователь + товар + количество (уникальная пара) |
| `orders` | пользователь, дата, сумма, статус, карта |
| `order_items` | снимок позиций заказа: название, цена, количество |

## Заметки

- Это демо: H2 Console открыт, CSRF для `/api/**` отключён, платежи имитируются.
  Для продакшена — PostgreSQL, Flyway, JWT/OAuth2, закрытый H2 Console.
- `spring.jpa.open-in-view=false`, поэтому ленивые коллекции загружаются запросами
  с `join fetch` там, где они нужны шаблонам.
- План развития — в [docs/ROADMAP.md](docs/ROADMAP.md).
