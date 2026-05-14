# Веб-сервис «Аптека» — поиск лекарств, сравнение цен, бронирование

## Запуск через Docker Compose

Полный стек (PostgreSQL, Redis, Backend, Frontend):

```bash
docker compose -f docker-compose.yml up -d --build
```

- Frontend: http://localhost
- Backend API: http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html

- Тестовые учётные записи: [docs/TEST_USERS.md](docs/TEST_USERS.md)
- Запуск тестов (JUnit): [docs/UNIT_TESTS.md](docs/UNIT_TESTS.md)
- Передача проекта и ПО с версиями: [docs/PEREDACHA_PROEKTA.md](docs/PEREDACHA_PROEKTA.md)

## Ошибка 502 Bad Gateway

Если при запросах возникает 502:

1. **Пересоберите и перезапустите контейнеры:**
   ```bash
   docker compose -f docker-compose.yml down
   docker compose -f docker-compose.yml up -d --build
   ```

2. **Проверьте логи backend** (запуск может занять 1–2 минуты):
   ```bash
   docker compose -f docker-compose.yml logs -f backend
   ```

3. **Проверьте, что backend отвечает:**
   ```bash
   curl http://localhost:8082/actuator/health
   ```

4. Если backend падает при старте — смотрите логи. Часто причина в миграциях БД или Redis.

## Локальная разработка

Только БД и Redis:

```bash
docker compose -f compose.yaml up -d
```

Backend:
```bash
./mvnw spring-boot:run
```

Frontend:
```bash
cd frontend && npm install && npm run dev
```
