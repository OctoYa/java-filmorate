# java-filmorate
Template repository for Filmorate project.

## Схема базы данных

![Схема базы данных](schema.png)

### Пояснение к структуре
База данных состоит из основных сущностей (`films`, `users`), справочников (`genres`, `mpa`, `friendship_statuses`) и связующих таблиц для отношений «многие-ко-многим» (`film_genres`, `film_likes`, `user_friends`).

### Примеры основных SQL-запросов

**1. Получение списка всех фильмов с рейтингом MPA:**
```sql
SELECT f.id,
       f.name,
       f.description,
       f.release_date,
       f.duration,
       m.name AS mpa_rating
FROM films AS f
LEFT JOIN mpa AS m ON f.mpa_id = m.id;
```

**2. Получение топ-10 самых популярных фильмов (по количеству лайков):**
```sql
SELECT f.id,
       f.name,
       COUNT(fl.user_id) AS likes_count
FROM films AS f
LEFT JOIN film_likes AS fl ON f.id = fl.film_id
GROUP BY f.id, f.name
ORDER BY likes_count DESC
LIMIT 10;
```

**3. Получение списка друзей пользователя (на примере `user_id = 1`):**
```sql
SELECT u.id,
       u.login,
       u.name,
       fs.name AS status
FROM user_friends AS uf
JOIN users AS u ON uf.friend_id = u.id
JOIN friendship_statuses AS fs ON uf.status_id = fs.id
WHERE uf.user_id = 1;
```
