# REST API

Базовый адрес: `http://localhost:8080`.

- Публичные эндпоинты: товары и health.
- Остальные — требуют авторизации. Для API удобнее всего **HTTP Basic**:
  `-u demo:demo123`.
- Формат ошибок — `ProblemDetail` (RFC 7807).

## Товары

```bash
curl.exe -u demo:demo123 http://localhost:8080/api/products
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
curl.exe -u demo:demo123 http://localhost:8080/api/products/1
```

Ошибка для несуществующего товара:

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

Получить корзину:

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

Добавить товар (`201 Created`):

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

Удалить позицию (`204 No Content`):

```bash
curl.exe -u demo:demo123 -X DELETE http://localhost:8080/api/cart/items/1
```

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

## Оформление заказа

```bash
curl.exe -u demo:demo123 -H "Content-Type: application/json" ^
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
  "items": [
    { "productName": "Snickers", "unitPrice": 89.90, "quantity": 2, "lineTotal": 179.80 }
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

## Заказы

```bash
curl.exe -u demo:demo123 http://localhost:8080/api/orders
curl.exe -u demo:demo123 http://localhost:8080/api/orders/1
```

## Аутентификация без Basic

Можно сначала войти формой и переиспользовать cookie:

```powershell
$s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$login = Invoke-WebRequest http://localhost:8080/login -WebSession $s
$csrf = [regex]::Match($login.Content, 'name="_csrf"[^>]*value="([^"]+)"').Groups[1].Value
Invoke-WebRequest http://localhost:8080/login -Method Post -WebSession $s `
  -Body @{username='demo';password='demo123';_csrf=$csrf}
Invoke-RestMethod http://localhost:8080/api/cart -WebSession $s
```
