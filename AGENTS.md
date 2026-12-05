# AGENTS.md — правила для этого репозитория

## Что это

Sweet Shop — демо-магазин конфет: Spring Boot 3.5, Thymeleaf, Spring Data JPA,
Spring Security, Flyway. H2 (file) в dev, PostgreSQL в prod. Страницы + REST API
в одном приложении, плюс Docker и Kubernetes-манифесты.

## Запуск и проверка

```powershell
.\gradlew.bat bootRun     # http://localhost:8080, профиль dev
.\gradlew.bat test        # 21 тест + JaCoCo
.\gradlew.bat build       # то же, что в CI
docker compose up --build # PostgreSQL + приложение
```

Демо-данные создаются автоматически при пустой БД и `shop.demo-data=true`
(`config/DataInitializer`). Сброс dev-базы: удалить `data/` и перезапустить.

## Структура

Пакеты по фичам: `product`, `cart`, `card`, `order`, `user`, `web` (страницы и админка),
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
  Для `/api/**` CSRF отключён осознанно: API stateless и использует Basic.
- Схему БД меняем только новой Flyway-миграцией `V{n}__*.sql`, не через `ddl-auto`.
- Порядок блокировок при оплате: корзина → карта → товары. Не менять без анализа deadlock.
- Все файлы UTF-8; `.bat`/`.cmd` — CRLF.

## Как добавить фичу

1. Сущность + репозиторий в своём пакете.
2. Сервис с бизнес-логикой и транзакциями.
3. Страница (`web` + шаблон) и/или API (`api` + модель).
4. Тесты: хотя бы один на успех и один на ошибку.
5. Миграция Flyway, если меняется схема.
6. `.\gradlew.bat build`, затем коммит `feat(scope): ...`.

## Инфраструктура

- `Dockerfile` — multi-stage, non-root, healthcheck.
- `k8s/` — namespace, secret, configmap, postgres, deployment, service, HPA, ingress.
- `.github/workflows/ci.yml` — сборка, тесты, артефакты отчётов и покрытия.
- Секреты не коммитить: только переменные окружения и `Secret`-плейсхолдеры.
