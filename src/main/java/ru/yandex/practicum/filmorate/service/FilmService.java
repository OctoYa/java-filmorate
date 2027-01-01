package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.director.DirectorStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
public class FilmService {

    private static final LocalDate CINEMA_BIRTHDAY = LocalDate.of(1895, 12, 28);

    private final FilmStorage filmStorage;
    private final UserService userService;
    private final MpaStorage mpaStorage;
    private final GenreStorage genreStorage;
    private final DirectorStorage directorStorage;

    @Autowired
    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       UserService userService,
                       MpaStorage mpaStorage,
                       GenreStorage genreStorage,
                       DirectorStorage directorStorage) {
        this.filmStorage = filmStorage;
        this.userService = userService;
        this.mpaStorage = mpaStorage;
        this.genreStorage = genreStorage;
        this.directorStorage = directorStorage;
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

    @Transactional
    public Film create(Film film) {
        validateReleaseDate(film.getReleaseDate());
        validateMpaAndGenres(film);
        validateDirectors(film);

        Film createdFilm = filmStorage.create(film);
        log.info("Добавлен новый фильм: id={}, name='{}'", createdFilm.getId(), createdFilm.getName());
        return createdFilm;
    }

    @Transactional
    public Film update(Film newFilm) {
        if (newFilm.getId() == null) {
            log.warn("Ошибка валидации при обновлении фильма: не указан id");
            throw new ValidationException("Id фильма должен быть указан");
        }

        findById(newFilm.getId());
        validateReleaseDate(newFilm.getReleaseDate());
        validateMpaAndGenres(newFilm);
        validateDirectors(newFilm);

        Film updatedFilm = filmStorage.update(newFilm);
        log.info("Обновлён фильм с id={}: {}", updatedFilm.getId(), updatedFilm);
        return updatedFilm;
    }

    public Collection<Film> getFilmsByLikes(Long directorId) {
        directorStorage.getDirectorById(directorId)
                .orElseThrow(() -> new NotFoundException("Режиссёр с id=" + directorId + " не найден"));
        return directorStorage.getFilmsByLikes(directorId);
    }

    public Collection<Film> getFilmsByYear(Long directorId) {
        directorStorage.getDirectorById(directorId)
                .orElseThrow(() -> new NotFoundException("Режиссёр с id=" + directorId + " не найден"));
        return directorStorage.getFilmsByYear(directorId);
    }

    @Transactional
    public void addLike(Long filmId, Long userId) {
        findById(filmId);
        userService.findById(userId);

        filmStorage.addLike(filmId, userId);
        log.info("Пользователь id={} поставил лайк фильму id={}", userId, filmId);
    }

    @Transactional
    public void removeLike(Long filmId, Long userId) {
        findById(filmId);
        userService.findById(userId);

        filmStorage.removeLike(filmId, userId);
        log.info("Пользователь id={} удалил лайк у фильма id={}", userId, filmId);
    }

    public List<Film> getPopularFilms(int count) {
        log.debug("Формирование списка из {} наиболее популярных фильмов", count);
        return filmStorage.getPopular(count);
    }

    private void validateReleaseDate(LocalDate releaseDate) {
        if (releaseDate.isBefore(CINEMA_BIRTHDAY)) {
            log.warn("Ошибка валидации даты релиза: {} раньше 28.12.1895", releaseDate);
            throw new ValidationException("Дата релиза не может быть раньше 28 декабря 1895 года");
        }
    }

    private void validateMpaAndGenres(Film film) {
        if (film.getMpa() != null) {
            int mpaId = film.getMpa().getId();
            mpaStorage.findById(mpaId)
                    .orElseThrow(() -> {
                        log.warn("Рейтинг MPA с id={} не найден", mpaId);
                        return new NotFoundException("Рейтинг MPA с id=" + mpaId + " не найден");
                    });
        }

        if (film.getGenres() != null && !film.getGenres().isEmpty()) {
            Set<Integer> existingGenreIds = genreStorage.findAll().stream()
                    .map(Genre::getId)
                    .collect(Collectors.toSet());

            for (Genre genre : film.getGenres()) {
                if (!existingGenreIds.contains(genre.getId())) {
                    log.warn("Жанр с id={} не найден", genre.getId());
                    throw new NotFoundException("Жанр с id=" + genre.getId() + " не найден");
                }
            }
        }
    }

    private void validateDirectors(Film film) {
        if (film.getDirectors() == null || film.getDirectors().isEmpty()) {
            return;
        }
        Set<Long> existingDirectorIds = directorStorage.getAllDirectors().stream()
                .map(Director::getId)
                .collect(Collectors.toSet());

        for (Director director : film.getDirectors()) {
            if (!existingDirectorIds.contains(director.getId())) {
                log.warn("Режиссёр с id={} не найден", director.getId());
                throw new NotFoundException("Режиссёр с id=" + director.getId() + " не найден");
            }
        }
    }
}