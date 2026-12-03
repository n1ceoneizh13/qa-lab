# AGENTS.md — правила для этого репозитория

## Что это

Sweet Shop — демо-магазин конфет: Spring Boot 3.5, Thymeleaf, Spring Data JPA,
Spring Security, H2 (file mode). Страницы + REST API в одном приложении.

## Запуск и проверка

```powershell
.\gradlew.bat bootRun     # http://localhost:8080
.\gradlew.bat test        # 9 тестов
.\gradlew.bat build       # то же, что в CI
```

Демо-данные создаются автоматически при пустой БД (`config/DataInitializer`).
Сброс: удалить `data/` и перезапустить.

## Структура

Пакеты по фичам: `product`, `cart`, `card`, `order`, `user`, `web` (страницы),
`api` (REST), `config`. Не складывать всё в `controller/service/repository`.

## Соглашения

- Java 21, DTO — `record`, без Lombok.
- Сущности не отдаются наружу: для API есть `api/ApiModels`, для страниц — `CartLine` и т.п.
- Ошибки бизнес-логики — `ShopException` со статусом; API превращает их в `ProblemDetail`.
- MVC-контроллеры ловят `ShopException` и показывают flash-сообщение, не 500.
- Транзакции: `@Transactional` на изменении, `readOnly = true` на чтении.
- `open-in-view=false`: ленивые коллекции достаём `join fetch` (см. `OrderRepository`).
- Деньги — только `BigDecimal`, сравнение через `compareTo`.
- Формы отправляются с CSRF (Thymeleaf `th:action` добавляет токен сам).
  Для `/api/**` CSRF отключён осознанно — это демо.
- Все файлы UTF-8; `.bat`/`.cmd` — CRLF.

## Как добавить фичу

1. Сущность + репозиторий в своём пакете.
2. Сервис с бизнес-логикой и транзакциями.
3. Страница (`web` + шаблон) и/или API (`api` + модель).
4. Тесты: хотя бы один на успех и один на ошибку.
5. `.\gradlew.bat build`, затем коммит `feat(scope): ...`.
