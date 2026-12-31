package ru.yandex.practicum.filmorate;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.filmorate.controller.FilmController;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.service.DirectorService;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.film.InMemoryFilmStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaStorage;
import ru.yandex.practicum.filmorate.storage.user.InMemoryUserStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FilmValidationTest {

    private Validator validator;
    private FilmController filmController;

    @BeforeEach
    void setUp() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();

        FilmStorage filmStorage = new InMemoryFilmStorage();
        UserStorage userStorage = new InMemoryUserStorage();
        UserService userService = new UserService(userStorage);

        MpaStorage dummyMpaStorage = new MpaStorage() {
            @Override
            public Collection<Mpa> findAll() {
                return List.of();
            }

            @Override
            public Optional<Mpa> findById(int id) {
                return Optional.of(new Mpa(id, "PG-13"));
            }
        };

        GenreStorage dummyGenreStorage = new GenreStorage() {
            @Override
            public Collection<Genre> findAll() {
                return List.of();
            }

            @Override
            public Optional<Genre> findById(int id) {
                return Optional.of(new Genre(id, "Фантастика"));
            }
        };

        FilmService filmService = new FilmService(filmStorage, userService,
                dummyMpaStorage, dummyGenreStorage, null);
        filmController = new FilmController(filmService, null);
    }

    private Film createValidFilm() {
        Film film = new Film();
        film.setName("Интерстеллар");
        film.setDescription("Фантастический эпос о путешествиях во времени и пространстве.");
        film.setReleaseDate(LocalDate.of(2014, 11, 6));
        film.setDuration(169);
        film.setMpa(new Mpa(3, "PG-13"));
        return film;
    }

    @Test
    void shouldPassValidationWhenFilmIsValid() {
        Film film = createValidFilm();
        Set<ConstraintViolation<Film>> violations = validator.validate(film);
        assertTrue(violations.isEmpty(), "Валидный фильм не должен вызывать ошибок");
    }

    @Test
    void shouldFailWhenNameIsBlank() {
        Film film = createValidFilm();
        film.setName("   ");
        assertFalse(validator.validate(film).isEmpty(), "Пустое название фильма не должно проходить валидацию");
    }

    @Test
    void shouldValidateDescriptionLengthBoundaryConditions() {
        Film film = createValidFilm();

        film.setDescription("A".repeat(200));
        assertTrue(validator.validate(film).isEmpty(), "Описание длиной ровно 200 символов должно быть валидным");

        film.setDescription("A".repeat(201));
        assertFalse(validator.validate(film).isEmpty(), "Описание длиной 201 символ не должно проходить валидацию");
    }

    @Test
    void shouldValidateReleaseDateBoundaryConditions() {
        Film film = createValidFilm();

        film.setReleaseDate(LocalDate.of(1895, 12, 28));
        assertDoesNotThrow(() -> filmController.create(film), "Дата 28.12.1895 должна быть валидной");

        film.setReleaseDate(LocalDate.of(1895, 12, 27));
        assertThrows(ValidationException.class, () -> filmController.create(film),
                "Дата раньше 28.12.1895 должна вызывать исключение");
    }

    @Test
    void shouldValidateDurationBoundaryConditions() {
        Film film = createValidFilm();

        film.setDuration(0);
        assertFalse(validator.validate(film).isEmpty(), "Нулевая продолжительность не должна проходить валидацию");

        film.setDuration(-1);
        assertFalse(validator.validate(film).isEmpty(), "Отрицательная продолжительность не должна проходить валидацию");

        film.setDuration(1);
        assertTrue(validator.validate(film).isEmpty(), "Продолжительность 1 минута должна быть валидной");
    }

    @Test
    void shouldFailOnEmptyFilmObject() {
        Film emptyFilm = new Film();
        Set<ConstraintViolation<Film>> violations = validator.validate(emptyFilm);
        assertFalse(violations.isEmpty(), "Пустой объект Film не должен проходить валидацию");
    }
}
