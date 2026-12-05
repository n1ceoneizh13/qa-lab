# План тестирования — Sweet Shop

## 1. Цель и объём

Проверить, что магазин корректно и безопасно проводит пользователя по основному
сценарию «регистрация → витрина → корзина → оплата → заказ → отмена», а также что
REST API, админка и граничные случаи оплаты ведут себя предсказуемо.

**В объёме:**

- веб-интерфейс: вход, регистрация, витрина, корзина, оплата, заказы, отмена;
- админ-панель: товары, карты, пользователи, заказы;
- REST API: товары, корзина, карты, оплата, заказы, отмена, ошибки;
- безопасность: доступ по ролям, CSRF, Basic, lockout, отсутствие утечек;
- данные: инварианты остатков, балансов, идемпотентность, конкурентность.

**Вне объёма:** реальный эквайринг, доставка, email/SMS, платёжные шлюзы.

## 2. Стратегия

| Уровень | Инструмент | Что проверяем |
|---|---|---|
| Модульные/сервисные | JUnit 5 + AssertJ | инварианты `Product`, `Card`, `CustomerOrder`, `CheckoutService` |
| Интеграционные (MVC) | MockMvc + Spring Security Test | доступ, CSRF, роли, 404, рендеринг |
| Контрактные (HTTP) | RestAssured | статусы, JSON, ProblemDetail, Basic, идемпотентность |
| Конкурентность | JUnit + пул потоков | двойное списание, блокировки |
| Ручные/исследовательские | Postman, браузер | UX, негативные сценарии, админка |

Приоритеты: **P0** — оплата, баланс, остатки, доступ; **P1** — корзина, заказы, API;
**P2** — админка, тексты, оформление.

## 3. Окружения

| Окружение | База | Профиль | Назначение |
|---|---|---|---|
| Local | H2 file | `dev` | разработка и ручные проверки |
| Test | H2 in-memory (изолированные БД) | `test` | автоматические тесты |
| Docker | PostgreSQL 16 | `prod` | проверка миграций и прод-конфига |
| K8s | PostgreSQL в кластере | `prod` | деплой, probes, масштабирование |

## 4. Тестовые данные

- Пользователи: `demo/demo123` (USER), `admin/admin123` (ADMIN).
- Карты demo: MIR 1500 ₽, VISA 42.50 ₽ (для нехватки средств), MASTERCARD 5000 ₽.
- Товары: 5 позиций по 10 шт.; цены 75.50–119.00 ₽.
- Сброс: удалить `data/` (dev) или `docker compose down -v` (Docker).

## 5. Критерии входа и выхода

**Вход:** сборка зелёная, миграции применяются, демо-данные загружены.

**Выход:**

- все P0/P1 тесты пройдены, дефектов уровня Critical/Blocker нет;
- `.\gradlew.bat build` успешен, 21 тест зелёный;
- ручной smoke-сценарий оплаты и отмены пройден;
- в логах нет `ERROR` на основном сценарии.

## 6. Риски

| Риск | Влияние | Митигация |
|---|---|---|
| Двойное списание при параллельной оплате | Critical | пессимистичные блокировки + `ConcurrentCheckoutTest` |
| Отрицательный остаток/баланс | High | инварианты в сущностях, проверка под блокировкой |
| Повторная отправка формы | High | `Idempotency-Key`, уникальный индекс `(user_id, key)` |
| Доступ к чужому заказу/карте | High | проверка владельца в запросах, тесты |
| Обход CSRF | High | CSRF включён для форм, тест на POST без токена |
| Утечка стека/деталей | Medium | `include-stacktrace=never`, ProblemDetail |
| H2 Console в проде | Medium | отдельная цепочка только для профиля `dev` |

## 7. Матрица покрытия требований

| Требование | Тест/проверка |
|---|---|
| Публичная витрина и API товаров | `productsPageIsPublicAndShowsCandies`, `productsApiIsPublic` |
| Вход обязателен для корзины | `cartPageRequiresLogin`, `ordersApiRequiresLogin` |
| Роли и админка | `adminPageIsForbiddenForRegularUser`, `adminPageIsAvailableForAdmin` |
| CSRF форм | `formPostWithoutCsrfTokenIsRejected` |
| Успешная оплата | `paysWithCardClearsCartAndDecreasesStock`, `ApiIT#fullCheckoutFlow…` |
| Нехватка средств | `rejectsPaymentWhenCardBalanceIsTooLow` |
| Нехватка остатка | `rejectsPaymentWhenStockIsLowerThanCartQuantity` |
| Чужая карта | `rejectsPaymentForAnotherUsersCard` |
| Идемпотентность | `idempotencyKeyReturnsSameOrderAndChargesOnce`, `ApiIT` |
| Отмена и возврат | `cancelRestoresBalanceAndStock`, `ApiIT` |
| Конкурентность | `twoParallelCheckoutsCreateOnlyOneOrder` |
| 404 вместо 500 | `missingOrderReturns404InsteadOf500` |
| Валидация API | `ApiIT#unauthorizedAndValidationErrorsAreProblemDetails` |

## 8. Отчётность

- Автотесты: `build/reports/tests/test/index.html`.
- Покрытие: `build/reports/jacoco/test/html/index.html`, артефакт в CI.
- Дефекты: [bug-reports.md](bug-reports.md).
- Чек-лист ручной проверки: [checklist.md](checklist.md).
