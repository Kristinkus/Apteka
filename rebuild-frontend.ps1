# Пересборка frontend без кэша (для отображения кнопки "Войти через Google")
docker compose build --no-cache frontend
docker compose up -d frontend
