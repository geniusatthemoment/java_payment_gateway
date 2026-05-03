# Payment Gateway Simulator

Проект на **Java (Spring Boot)** с инфраструктурой: **Docker, Prometheus, Grafana и CI/CD**.

## О проекте

Сервис эмулирует базовый платежный шлюз:
- создание платежа,
- подтверждение платежа,
- возврат платежа,
- идемпотентность операций,
- webhook-уведомления с подписью и повторной доставкой при ошибках.

## Возможности

- `POST /api/v1/payments` — создание платежа
- `POST /api/v1/payments/{id}/confirm` — подтверждение платежа
- `POST /api/v1/payments/{id}/refund` — возврат платежа
- аутентификация по API-ключу (`X-Api-Key`)
- идемпотентность (`X-Idempotency-Key`)
- подпись вебхуков через `HMAC SHA-256`
- retry/backoff для доставки вебхуков
- метрики через `/actuator/prometheus`

## Технологический стек

### Backend
- Java 17
- Spring Boot 3.3.x
- Spring Web
- Spring Security
- Spring Data JPA
- Flyway
- PostgreSQL
- Maven
- JUnit 5

### SRE / Инфраструктура
- Docker / Docker Compose
- Prometheus
- Grafana
- GitHub Actions (CI/CD)

## Быстрый старт

### Требования
- Docker + Docker Compose
- Java 17
- Maven 3.9+

### 1) Запуск всего стека

```bash
docker-compose up -d --build
```

### 2) Проверка сервисов

- health приложения: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- targets Prometheus: [http://localhost:9090/targets](http://localhost:9090/targets)
- Grafana: [http://localhost:3000](http://localhost:3000)

Доступ в Grafana:
- логин: `admin`
- пароль: `admin`

### 3) Остановка стека

```bash
docker-compose down -v
```

## Демо-мерчант

Тестовые данные добавляются миграцией Flyway:
- `merchantId`: `7f3530d8-5fb8-4e38-8ec6-68f3ddf7e48a`
- `apiKey`: `demo-merchant-api-key-123`

## Пример API

### Создание платежа

```bash
curl -s -X POST http://localhost:8080/api/v1/payments \
  -H 'Content-Type: application/json' \
  -H 'X-Api-Key: demo-merchant-api-key-123' \
  -H 'X-Idempotency-Key: create-order-1' \
  -d '{
    "merchantPaymentId":"order-1",
    "amountMinor":10000,
    "currency":"USD",
    "description":"demo",
    "customerEmail":"buyer@example.com",
    "customerIp":"8.8.8.8"
  }'
```

### Подтверждение и возврат

```bash
PAYMENT_ID=<id>

curl -s -X POST "http://localhost:8080/api/v1/payments/$PAYMENT_ID/confirm" \
  -H 'X-Api-Key: demo-merchant-api-key-123' \
  -H 'X-Idempotency-Key: confirm-order-1'

curl -s -X POST "http://localhost:8080/api/v1/payments/$PAYMENT_ID/refund" \
  -H 'X-Api-Key: demo-merchant-api-key-123' \
  -H 'X-Idempotency-Key: refund-order-1'
```

## Мониторинг

Prometheus собирает метрики из:
- `app:8080/actuator/prometheus`
- `prometheus:9090`

Настроенные алерты:
- `PaymentGatewayDown`
- `High5xxErrorRate`
- `DeadWebhookEventsDetected`

## CI/CD

Workflow: [`.github/workflows/ci.yml`](.github/workflows/ci.yml)

- **CI**: запуск тестов и сборка jar
- **CD**: сборка Docker-образа при `push`
- опциональный push в GHCR в ветке `main`, если задан `GHCR_TOKEN`

## Полезные команды

```bash
make up
make ps
make logs
make test
make down
```

## Структура проекта

- [`docker-compose.yml`](docker-compose.yml)
- [`Dockerfile`](Dockerfile)
- [`infra/prometheus/prometheus.yml`](infra/prometheus/prometheus.yml)
- [`infra/prometheus/alerts.yml`](infra/prometheus/alerts.yml)
- [`infra/grafana/provisioning/datasources/datasource.yml`](infra/grafana/provisioning/datasources/datasource.yml)
- [`infra/grafana/provisioning/dashboards/dashboard.yml`](infra/grafana/provisioning/dashboards/dashboard.yml)
- [`infra/grafana/dashboards/payment-gateway-overview.json`](infra/grafana/dashboards/payment-gateway-overview.json)
- [`src/main/java`](src/main/java)
- [`src/main/resources/db/migration`](src/main/resources/db/migration)
