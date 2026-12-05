# Kubernetes для QA: деплой Sweet Shop шаг за шагом

Это учебный маршрут: от «что такое под» до проверки rolling update и HPA на реальном
приложении. Все команды — для локального кластера (Docker Desktop, minikube или kind).

## 0. Что понадобится

- Docker (Docker Desktop с включённым Kubernetes, либо minikube/kind);
- `kubectl`;
- собранный образ приложения.

```powershell
docker build -t sweet-shop:1.0.0 .
```

> Для minikube/kind образ нужно положить внутрь кластера:
> `minikube image load sweet-shop:1.0.0` или `kind load docker-image sweet-shop:1.0.0`.
> Docker Desktop видит локальные образы напрямую.

## 1. Модель в одном абзаце

**Pod** — минимальная единица запуска (один или несколько контейнеров). **Deployment**
держит нужное число одинаковых подов и умеет обновлять их без простоя. **Service** даёт
подам стабильное имя и балансирует трафик. **ConfigMap** и **Secret** хранят настройки.
**StatefulSet** — для баз, которым нужны стабильные имена и диски. **Ingress** — HTTP-вход
в кластер. **HPA** масштабирует поды по CPU.

## 2. Порядок применения

```powershell
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/01-secret.yaml
kubectl apply -f k8s/02-configmap.yaml
kubectl apply -f k8s/03-postgres.yaml
kubectl apply -f k8s/04-app-deployment.yaml
kubectl apply -f k8s/05-app-service.yaml
kubectl apply -f k8s/06-hpa.yaml
# ingress — только если установлен ingress-nginx
kubectl apply -f k8s/07-ingress.yaml
```

Можно и одной командой, порядок файлов задан префиксами:

```powershell
kubectl apply -f k8s/
```

Проверка:

```powershell
kubectl -n sweetshop get pods,svc,deploy,statefulset
kubectl -n sweetshop rollout status deploy/sweet-shop --timeout=180s
```

Ожидаемо: `postgres-0` — `Running`, два пода `sweet-shop-*` — `Running` и `READY 1/1`.

## 3. Разбор манифестов

### Namespace

Изолирует ресурсы стенда. Все объекты ниже создаются в `sweetshop`.

### Secret и ConfigMap

- `Secret sweet-shop-db` — логин/пароль/имя БД. В учебнике значения в `stringData`
  (kubectl сам закодирует в base64). В реальном кластере так нельзя: используйте
  External Secrets, Sealed Secrets или Vault.
- `ConfigMap sweet-shop-config` — несекретные переменные: профиль `prod`, `DB_URL`,
  флаг демо-данных, `JAVA_OPTS`.

Приложение читает их как переменные окружения — Spring Boot сам сопоставляет
`DB_URL` → `spring.datasource.url`.

### PostgreSQL (`StatefulSet` + headless `Service`)

- `clusterIP: None` — headless-сервис: DNS `postgres` указывает на поды напрямую,
  это нужно StatefulSet.
- `volumeClaimTemplates` создаёт PVC на каждый под; данные переживают перезапуск.
- `pg_isready` в readiness/liveness — база не получает трафик, пока не готова.

### Приложение (`Deployment`)

- `replicas: 2` — приложение stateless, можно масштабировать.
- `initContainer wait-for-postgres` ждёт порт 5432: pod не стартует раньше базы.
- `envFrom` подмешивает ConfigMap, отдельные `secretKeyRef` — логин/пароль.
- **Probes:**
  - `startupProbe` даёт до 60 c на старт (Spring поднимается не мгновенно);
  - `readinessProbe` `/actuator/health/readiness` — готов ли принимать трафик;
  - `livenessProbe` `/actuator/health/liveness` — жив ли процесс, иначе рестарт.
- `securityContext`: non-root, read-only root filesystem, `drop: ALL`. Единственная
  запись — `/tmp` через `emptyDir`.
- `resources.requests/limits` — без requests планировщик не сможет корректно разместить
  поды, а HPA не сможет считать процент CPU.

### Service

`NodePort 30080` — самый простой доступ локально: `http://localhost:30080`.
В облаке обычно `LoadBalancer` или `Ingress`.

### HPA

Держит 2–5 реплик, цель — 70% CPU от `requests`. Требует установленного
metrics-server (в Docker Desktop включён, в minikube — `minikube addons enable metrics-server`).

### Ingress

Даёт `http://sweet-shop.local` вместо порта. Нужен ingress-контроллер и запись в hosts:

```powershell
# Windows, PowerShell от администратора
Add-Content C:\Windows\System32\drivers\etc\hosts "127.0.0.1 sweet-shop.local"
```

## 4. Доступ к приложению

```powershell
kubectl -n sweetshop port-forward svc/sweet-shop 8080:80
```

Откройте http://localhost:8080. Демо-логины те же: `demo/demo123`, `admin/admin123`.

Проверка здоровья:

```powershell
kubectl -n sweetshop exec deploy/sweet-shop -- wget -qO- http://127.0.0.1:8080/actuator/health
```

## 5. Smoke-тест в кластере

1. Витрина открывается, 5 товаров.
2. Вход `demo/demo123`.
3. Добавить 2 Snickers, оплатить картой MIR.
4. Заказ `PAID`, баланс уменьшился на 179.80 ₽.
5. Отменить заказ — баланс и остаток вернулись.
6. `/admin` под `admin/admin123` открывается, под `demo` — `403`.
7. `GET /api/products` — `200`; `GET /api/cart` без Basic — `401`.

## 6. Наблюдаемость и отладка

```powershell
# логи всех подов приложения
kubectl -n sweetshop logs -l app.kubernetes.io/name=sweet-shop --tail=100 -f

# события namespace — первое место при CrashLoopBackOff / ImagePullBackOff
kubectl -n sweetshop get events --sort-by=.lastTimestamp

# описание пода: probes, рестарты, причины
kubectl -n sweetshop describe pod -l app.kubernetes.io/name=sweet-shop

# зайти внутрь
kubectl -n sweetshop exec -it deploy/sweet-shop -- sh

# метрики (нужен metrics-server)
kubectl -n sweetshop top pods
```

Типовые проблемы:

| Симптом | Причина | Что делать |
|---|---|---|
| `ImagePullBackOff` | образа нет в кластере | `minikube image load` / `kind load` / собрать с тегом |
| `CrashLoopBackOff` | падение при старте | `logs`, чаще всего БД или миграции |
| Под `Running`, но `0/1` | readiness не проходит | `describe`, проверить `/actuator/health/readiness` |
| `Pending` | нет ресурсов/PVC | `describe pod`, `get pvc`, `get events` |
| `Init:0/1` долго | ждёт PostgreSQL | проверить `postgres-0`, Secret, DNS |

## 7. Rolling update без простоя

Соберите новую версию и обновите образ:

```powershell
docker build -t sweet-shop:1.0.1 .
kubectl -n sweetshop set image deploy/sweet-shop app=sweet-shop:1.0.1
kubectl -n sweetshop rollout status deploy/sweet-shop
```

Во время rollout в другом окне:

```powershell
while ($true) { (Invoke-WebRequest http://localhost:30080/actuator/health -UseBasicParsing).StatusCode; Start-Sleep -Milliseconds 300 }
```

Все ответы должны быть `200`: `maxUnavailable: 0` и readiness-проба не пускают трафик
в неготовый под.

Откат:

```powershell
kubectl -n sweetshop rollout undo deploy/sweet-shop
```

## 8. Проверка самовосстановления

```powershell
# удалить один под — Deployment создаст новый
kubectl -n sweetshop delete pod -l app.kubernetes.io/name=sweet-shop --wait=false
kubectl -n sweetshop get pods -w
```

Приложение остаётся доступным: второй под обслуживает трафик.

## 9. Масштабирование

Вручную:

```powershell
kubectl -n sweetshop scale deploy/sweet-shop --replicas=4
kubectl -n sweetshop get pods
```

Через HPA (нужна нагрузка или metrics-server):

```powershell
kubectl -n sweetshop get hpa
kubectl -n sweetshop describe hpa sweet-shop
```

HPA меняет число реплик, но PostgreSQL остаётся один — это осознанное упрощение.
В проде база живёт вне кластера или управляется оператором.

## 10. Уборка

```powershell
kubectl delete -f k8s/
```

PVC от StatefulSet по умолчанию остаются. Удалить данные:

```powershell
kubectl -n sweetshop delete pvc -l app.kubernetes.io/name=postgres
```

## 11. Что проверить как QA

- [ ] Все поды `Running` и `READY 1/1`, рестартов нет.
- [ ] Readiness закрывает трафик при старте: во время rollout нет `502/503`.
- [ ] Liveness перезапускает под, если процесс «завис» (можно временно сломать health).
- [ ] `initContainer` не даёт приложению стартовать раньше БД.
- [ ] После удаления пода сервис не падает.
- [ ] HPA увеличивает реплики под CPU-нагрузкой и снижает обратно.
- [ ] Секреты не видны в `describe pod` и в логах.
- [ ] PVC переживает перезапуск: заказы не пропадают после `delete pod`.
- [ ] Ingress отдаёт приложение по имени, HTTPS-терминация настроена (следующий шаг).
- [ ] Логи содержат `X-Request-Id`, по нему можно найти запрос.

## 12. Куда дальше

- HTTPS: cert-manager + Let's Encrypt в Ingress.
- PostgreSQL в проде: оператор (CloudNativePG/Zalando) или managed-сервис.
- Секреты: External Secrets + Vault.
- Наблюдаемость: Prometheus Operator, Grafana, Loki, OpenTelemetry.
- Деплой: Helm-чарт, GitOps (Argo CD), canary/blue-green.
