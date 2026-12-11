package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.FilmStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class FilmService {

    private static final LocalDate CINEMA_BIRTHDAY = LocalDate.of(1895, 12, 28);

    private final FilmStorage filmStorage;
    private final UserService userService;

    @Autowired
    public FilmService(FilmStorage filmStorage, UserService userService) {
        this.filmStorage = filmStorage;
        this.userService = userService;
    }

    public Collection<Film> findAll() {
        return filmStorage.findAll();
    }

    public Film findById(Long id) {
        return filmStorage.findById(id)
                .orElseThrow(() -> {
                    log.warn("Фильм с id={} не найден", id);
                    return new NotFoundException("Фильм с id = " + id + " не найден");
                });
    }

    public Film create(Film film) {
        validateReleaseDate(film.getReleaseDate());
        Film createdFilm = filmStorage.create(film);
        log.info("Добавлен новый фильм: id={}, name='{}'", createdFilm.getId(), createdFilm.getName());
        return createdFilm;
    }

    public Film update(Film newFilm) {
        if (newFilm.getId() == null) {
            log.warn("Ошибка валидации при обновлении фильма: не указан id");
            throw new ValidationException("Id фильма должен быть указан");
        }

        findById(newFilm.getId());
        validateReleaseDate(newFilm.getReleaseDate());

        Film updatedFilm = filmStorage.update(newFilm);
        log.info("Обновлён фильм с id={}: {}", updatedFilm.getId(), updatedFilm);
        return updatedFilm;
    }

    public void addLike(Long filmId, Long userId) {
        Film film = findById(filmId);
        userService.findById(userId);

        boolean added = film.getLikes().add(userId);
        if (!added) {
            log.debug("Пользователь id={} уже ставил лайк фильму id={}", userId, filmId);
        }
        log.info("Пользователь id={} поставил лайк фильму id={} (всего лайков: {})",
                userId, filmId, film.getLikes().size());
    }

    public void removeLike(Long filmId, Long userId) {
        Film film = findById(filmId);
        userService.findById(userId);

        film.getLikes().remove(userId);
        log.info("Пользователь id={} удалил лайк у фильма id={}", userId, filmId);
    }

    public List<Film> getPopularFilms(int count) {
        log.debug("Формирование списка из {} наиболее популярных фильмов", count);
        return filmStorage.findAll().stream()
                .sorted(Comparator.comparingInt((Film f) -> f.getLikes().size()).reversed())
                .limit(count)
                .collect(Collectors.toList());
    }

    private void validateReleaseDate(LocalDate releaseDate) {
        if (releaseDate.isBefore(CINEMA_BIRTHDAY)) {
            log.warn("Ошибка валидации даты релиза: {} раньше 28.12.1895", releaseDate);
            throw new ValidationException("Дата релиза не может быть раньше 28 декабря 1895 года");
        }
    }
}
