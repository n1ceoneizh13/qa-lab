# REST API

Базовый адрес: `http://localhost:8080`.

- Публично: `GET /api/products/**`, `/actuator/health`, OpenAPI.
- Остальное — **HTTP Basic**: `-u demo:demo123`.
- API **stateless**: сессионная cookie веб-формы его не аутентифицирует.
- Ошибки — `ProblemDetail` (RFC 7807) с `Content-Type: application/problem+json`.
- Неавторизованный запрос: `401` + `WWW-Authenticate: Basic realm="Sweet Shop API"`.
- Необязательный заголовок `X-Request-Id` принимается и возвращается в ответе.

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Требуется авторизация",
  "instance": "/api/cart"
}
```

## Товары

```bash
curl.exe http://localhost:8080/api/products
```

```json
[
  {
    "id": 1,
    "name": "Snickers",
    "description": "Арахис, карамель и нуга в молочном шоколаде",
    "price": 89.90,
    "stock": 10,
    "emoji": "🥜",
    "color": "#7b4b2a"
  }
]
```

```bash
curl.exe http://localhost:8080/api/products/1
```

Несуществующий товар:

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "Товар не найден",
  "instance": "/api/products/999"
}
```

## Корзина

```bash
curl.exe -u demo:demo123 http://localhost:8080/api/cart
```

```json
{
  "items": [
    {
      "itemId": 1,
      "productId": 1,
      "name": "Snickers",
      "unitPrice": 89.90,
      "quantity": 2,
      "lineTotal": 179.80,
      "stock": 10
    }
  ],
  "total": 179.80,
  "count": 2
}
```

Добавить (`201 Created`):

```bash
curl.exe -u demo:demo123 -H "Content-Type: application/json" ^
  -d "{\"productId\":1,\"quantity\":2}" ^
  http://localhost:8080/api/cart/items
```

Изменить количество (`quantity: 0` удаляет позицию):

```bash
curl.exe -u demo:demo123 -X PUT -H "Content-Type: application/json" ^
  -d "{\"quantity\":5}" ^
  http://localhost:8080/api/cart/items/1
```

Удалить (`204 No Content`):

```bash
curl.exe -u demo:demo123 -X DELETE http://localhost:8080/api/cart/items/1
```

Корзина одного пользователя сериализуется блокировкой строки пользователя, поэтому
параллельные изменения не теряют позиции.

## Карты

```bash
curl.exe -u demo:demo123 http://localhost:8080/api/cards
```

```json
[
  { "id": 1, "brand": "MIR", "lastFour": "4417", "holder": "DEMO BUYER", "balance": 1500.00 },
  { "id": 2, "brand": "VISA", "lastFour": "9082", "holder": "DEMO BUYER", "balance": 42.50 }
]
```

Карта должна принадлежать текущему пользователю — иначе `404 «Карта не найдена»`.

## Оформление заказа

Ключ идемпотентности можно передать заголовком `Idempotency-Key` или полем
`idempotencyKey` в теле (заголовок приоритетнее). Повтор с тем же ключом вернёт
тот же заказ и не спишет деньги ещё раз.

```bash
curl.exe -u demo:demo123 ^
  -H "Content-Type: application/json" ^
  -H "Idempotency-Key: 0d1f4a9e-2b7c-4f3a-9d10-6a5e8c2b1f77" ^
  -d "{\"cardId\":1}" ^
  http://localhost:8080/api/checkout
```

`201 Created`:

```json
{
  "id": 1,
  "number": 1001,
  "createdAt": "2026-12-04T18:20:31.114",
  "total": 179.80,
  "status": "PAID",
  "cardBrand": "MIR",
  "cardLastFour": "4417",
  "idempotencyKey": "0d1f4a9e-2b7c-4f3a-9d10-6a5e8c2b1f77",
  "items": [
    {
      "productId": 1,
      "productName": "Snickers",
      "unitPrice": 89.90,
      "quantity": 2,
      "lineTotal": 179.80
    }
  ]
}
```

Ошибки:

| Ситуация | Статус | `detail` |
|---|---|---|
| Пустая корзина | `400` | «Корзина пуста» |
| Недостаточно средств | `409` | «Недостаточно средств: на карте 42.50 ₽, нужно 179.80 ₽» |
| Товар закончился | `409` | «Товар «Snickers» закончился: осталось 2 шт.» |
| Чужая или несуществующая карта | `404` | «Карта не найдена» |
| Невалидное тело | `400` | `errors`: поля и сообщения |
| Битый JSON | `400` | «Некорректный JSON в теле запроса» |
| Ключ длиннее 64 символов | `400` | «Idempotency-Key не должен быть длиннее 64 символов» |

Пример ошибки валидации:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Запрос не прошёл валидацию",
  "instance": "/api/cart/items",
  "errors": {
    "quantity": "должно быть не меньше 1"
  }
}
```

## Заказы

```bash
curl.exe -u demo:demo123 http://localhost:8080/api/orders
curl.exe -u demo:demo123 http://localhost:8080/api/orders/1
```

Отмена оплаченного заказа возвращает деньги на карту и остатки на склад:

```bash
curl.exe -u demo:demo123 -X POST http://localhost:8080/api/orders/1/cancel
```

```json
{ "id": 1, "status": "CANCELLED", "total": 179.80, "...": "..." }
```

Повторная отмена — `409 «Заказ уже отменён»`. Чужой заказ — `404`.

## Пример на PowerShell

```powershell
$pair = "demo:demo123"
$auth = "Basic " + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes($pair))

Invoke-RestMethod http://localhost:8080/api/cart -Headers @{ Authorization = $auth }

Invoke-RestMethod http://localhost:8080/api/cart/items -Method Post `
  -Headers @{ Authorization = $auth } -ContentType "application/json" `
  -Body '{"productId":1,"quantity":2}'

Invoke-RestMethod http://localhost:8080/api/checkout -Method Post `
  -Headers @{ Authorization = $auth; "Idempotency-Key" = "manual-1" } `
  -ContentType "application/json" -Body '{"cardId":1}'
```

Готовая коллекция со всеми запросами и проверками:
[`postman/sweet-shop.postman_collection.json`](../postman/sweet-shop.postman_collection.json).
