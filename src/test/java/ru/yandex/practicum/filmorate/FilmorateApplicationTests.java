package ru.yandex.practicum.filmorate;

import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.mapper.DirectorRowMapper;
import ru.yandex.practicum.filmorate.mapper.FilmRowMapper;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.film.FilmDbStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmQueryHelper;
import ru.yandex.practicum.filmorate.storage.genre.GenreDbStorage;
import ru.yandex.practicum.filmorate.storage.mpa.MpaDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import({
        UserDbStorage.class,
        FilmDbStorage.class,
        MpaDbStorage.class,
        GenreDbStorage.class,
        FilmRowMapper.class,
        DirectorRowMapper.class,
        FilmQueryHelper.class
})
class FilmorateApplicationTests {

    private final UserDbStorage userStorage;
    private final FilmDbStorage filmStorage;
    private final MpaDbStorage mpaStorage;
    private final GenreDbStorage genreStorage;

    @Test
    @DisplayName("Создание пользователя и поиск по ID")
    public void testCreateAndFindUserById() {
        User newUser = createUser("test@mail.ru", "testLogin", "Test Name", LocalDate.of(1995, 5, 15));
        User createdUser = userStorage.create(newUser);

        Optional<User> userOptional = userStorage.findById(createdUser.getId());

        assertThat(userOptional)
                .isPresent()
                .hasValueSatisfying(user -> {
                    assertThat(user).hasFieldOrPropertyWithValue("id", createdUser.getId());
                    assertThat(user).hasFieldOrPropertyWithValue("email", "test@mail.ru");
                    assertThat(user).hasFieldOrPropertyWithValue("login", "testLogin");
                    assertThat(user).hasFieldOrPropertyWithValue("name", "Test Name");
                });
    }

    @Test
    @DisplayName("Обновление данных пользователя")
    public void testUpdateUser() {
        User user = userStorage.create(createUser("old@mail.ru", "oldLogin", "Old Name", LocalDate.of(1990, 1, 1)));

        user.setEmail("new@mail.ru");
        user.setLogin("newLogin");
        user.setName("New Name");
        userStorage.update(user);

        Optional<User> updatedUserOptional = userStorage.findById(user.getId());

        assertThat(updatedUserOptional)
                .isPresent()
                .hasValueSatisfying(updated -> {
                    assertThat(updated.getEmail()).isEqualTo("new@mail.ru");
                    assertThat(updated.getLogin()).isEqualTo("newLogin");
                    assertThat(updated.getName()).isEqualTo("New Name");
                });
    }

    @Test
    @DisplayName("Удаление пользователя по ID")
    public void testDeleteUserById() {
        User user = userStorage.create(createUser("delete@mail.ru", "deleteLogin", "Delete Me", LocalDate.of(2000, 1, 1)));

        userStorage.deleteById(user.getId());

        Optional<User> userOptional = userStorage.findById(user.getId());
        assertThat(userOptional).isEmpty();
    }

    @Test
    @DisplayName("Получение списка всех пользователей")
    public void testFindAllUsers() {
        User user1 = userStorage.create(createUser("u1@mail.ru", "user1", "User One", LocalDate.of(1991, 1, 1)));
        User user2 = userStorage.create(createUser("u2@mail.ru", "user2", "User Two", LocalDate.of(1992, 2, 2)));

        Collection<User> users = userStorage.findAll();

        assertThat(users)
                .isNotEmpty()
                .extracting(User::getId)
                .contains(user1.getId(), user2.getId());
    }

    @Test
    @DisplayName("Добавление в друзья и получение списка друзей")
    public void testAddAndGetFriends() {
        User user1 = userStorage.create(createUser("f1@mail.ru", "friend1", "Friend One", LocalDate.of(1993, 3, 3)));
        User user2 = userStorage.create(createUser("f2@mail.ru", "friend2", "Friend Two", LocalDate.of(1994, 4, 4)));

        userStorage.addFriend(user1.getId(), user2.getId());

        List<User> friends = userStorage.getFriends(user1.getId());
        assertThat(friends)
                .hasSize(1)
                .extracting(User::getId)
                .contains(user2.getId());
    }

    @Test
    @DisplayName("Удаление из друзей")
    public void testRemoveFriend() {
        User user1 = userStorage.create(createUser("rf1@mail.ru", "rfriend1", "RF One", LocalDate.of(1993, 3, 3)));
        User user2 = userStorage.create(createUser("rf2@mail.ru", "rfriend2", "RF Two", LocalDate.of(1994, 4, 4)));

        userStorage.addFriend(user1.getId(), user2.getId());
        userStorage.removeFriend(user1.getId(), user2.getId());

        List<User> friends = userStorage.getFriends(user1.getId());
        assertThat(friends).isEmpty();
    }

    @Test
    @DisplayName("Получение списка общих друзей")
    public void testGetCommonFriends() {
        User user1 = userStorage.create(createUser("cf1@mail.ru", "cuser1", "CU One", LocalDate.of(1990, 1, 1)));
        User user2 = userStorage.create(createUser("cf2@mail.ru", "cuser2", "CU Two", LocalDate.of(1990, 2, 2)));
        User commonFriend = userStorage.create(createUser("cf3@mail.ru", "common", "Common Friend", LocalDate.of(1990, 3, 3)));

        userStorage.addFriend(user1.getId(), commonFriend.getId());
        userStorage.addFriend(user2.getId(), commonFriend.getId());

        List<User> commonFriends = userStorage.getCommonFriends(user1.getId(), user2.getId());

        assertThat(commonFriends)
                .hasSize(1)
                .extracting(User::getId)
                .contains(commonFriend.getId());
    }

    @Test
    @DisplayName("Создание фильма и поиск по ID")
    public void testCreateAndFindFilmById() {
        Film newFilm = createFilm("Интерстеллар", "Фантастика про космос", LocalDate.of(2014, 11, 7), 169, 3, Set.of(new Genre(1, "Комедия")));
        Film createdFilm = filmStorage.create(newFilm);

        Optional<Film> filmOptional = filmStorage.findById(createdFilm.getId());

        assertThat(filmOptional)
                .isPresent()
                .hasValueSatisfying(film -> {
                    assertThat(film).hasFieldOrPropertyWithValue("id", createdFilm.getId());
                    assertThat(film).hasFieldOrPropertyWithValue("name", "Интерстеллар");
                    assertThat(film.getMpa().getId()).isEqualTo(3);
                    assertThat(film.getMpa().getName()).isEqualTo("PG-13");
                    assertThat(film.getGenres()).isNotEmpty();
                });
    }

    @Test
    @DisplayName("Обновление фильма")
    public void testUpdateFilm() {
        Film film = filmStorage.create(createFilm("Старое название", "Описание", LocalDate.of(2000, 1, 1), 100, 1, Set.of(new Genre(1, "Комедия"))));

        film.setName("Новое название");
        film.setDescription("Обновленное описание");
        film.setDuration(120);
        film.setMpa(new Mpa(2, "PG"));
        film.getGenres().clear();
        film.getGenres().add(new Genre(2, "Драма"));

        filmStorage.update(film);

        Optional<Film> updatedFilmOptional = filmStorage.findById(film.getId());

        assertThat(updatedFilmOptional)
                .isPresent()
                .hasValueSatisfying(updated -> {
                    assertThat(updated.getName()).isEqualTo("Новое название");
                    assertThat(updated.getDescription()).isEqualTo("Обновленное описание");
                    assertThat(updated.getDuration()).isEqualTo(120);
                    assertThat(updated.getMpa().getId()).isEqualTo(2);
                    assertThat(updated.getGenres())
                            .extracting(Genre::getId)
                            .containsExactly(2);
                });
    }

    @Test
    @DisplayName("Удаление фильма по ID")
    public void testDeleteFilmById() {
        Film film = filmStorage.create(createFilm("Удаляемый фильм", "Описание", LocalDate.of(2020, 1, 1), 90, 1, null));

        filmStorage.deleteById(film.getId());

        Optional<Film> filmOptional = filmStorage.findById(film.getId());
        assertThat(filmOptional).isEmpty();
    }

    @Test
    @DisplayName("Получение всех фильмов")
    public void testFindAllFilms() {
        Film film1 = filmStorage.create(createFilm("Фильм 1", "Описание 1", LocalDate.of(2021, 1, 1), 100, 1, null));
        Film film2 = filmStorage.create(createFilm("Фильм 2", "Описание 2", LocalDate.of(2022, 2, 2), 110, 2, null));

        Collection<Film> films = filmStorage.findAll();

        assertThat(films)
                .isNotEmpty()
                .extracting(Film::getId)
                .contains(film1.getId(), film2.getId());
    }

    @Test
    @DisplayName("Добавление и удаление лайка фильма")
    public void testAddAndRemoveLike() {
        Film film = filmStorage.create(createFilm("Фильм с лайком", "Описание", LocalDate.of(2023, 1, 1), 120, 1, null));
        User user = userStorage.create(createUser("like@mail.ru", "liker", "Liker Name", LocalDate.of(1999, 9, 9)));

        filmStorage.addLike(film.getId(), user.getId());
        List<Film> popularWithLike = filmStorage.getPopular(10);
        assertThat(popularWithLike).extracting(Film::getId).contains(film.getId());

        filmStorage.removeLike(film.getId(), user.getId());
    }

    @Test
    @DisplayName("Получение списка популярных фильмов")
    public void testGetPopularFilms() {
        Film film1 = filmStorage.create(createFilm("Мало популярный", "Описание", LocalDate.of(2021, 1, 1), 100, 1, null));
        Film film2 = filmStorage.create(createFilm("Супер популярный", "Описание", LocalDate.of(2022, 1, 1), 120, 2, null));

        User user1 = userStorage.create(createUser("u1_like@mail.ru", "u1like", "User 1", LocalDate.of(1995, 1, 1)));
        User user2 = userStorage.create(createUser("u2_like@mail.ru", "u2like", "User 2", LocalDate.of(1996, 2, 2)));

        filmStorage.addLike(film2.getId(), user1.getId());
        filmStorage.addLike(film2.getId(), user2.getId());
        filmStorage.addLike(film1.getId(), user1.getId());

        List<Film> popularFilms = filmStorage.getPopular(1);

        assertThat(popularFilms)
                .hasSize(1)
                .extracting(Film::getId)
                .containsExactly(film2.getId());
    }

    @Test
    @DisplayName("Получение списка всех рейтингов MPA")
    public void testFindAllMpa() {
        Collection<Mpa> mpaList = mpaStorage.findAll();

        assertThat(mpaList)
                .hasSize(5)
                .extracting(Mpa::getName)
                .containsExactly("G", "PG", "PG-13", "R", "NC-17");
    }

    @Test
    @DisplayName("Поиск рейтинга MPA по ID")
    public void testFindMpaById() {
        Optional<Mpa> mpaOptional = mpaStorage.findById(1);
        assertThat(mpaOptional)
                .isPresent()
                .hasValueSatisfying(mpa -> {
                    assertThat(mpa.getId()).isEqualTo(1);
                    assertThat(mpa.getName()).isEqualTo("G");
                });

        Optional<Mpa> nonExistentMpa = mpaStorage.findById(999);
        assertThat(nonExistentMpa).isEmpty();
    }

    @Test
    @DisplayName("Получение списка всех жанров")
    public void testFindAllGenres() {
        Collection<Genre> genres = genreStorage.findAll();

        assertThat(genres)
                .hasSize(6)
                .extracting(Genre::getName)
                .contains("Комедия", "Драма", "Мультфильм", "Триллер", "Документальный", "Боевик");
    }

    @Test
    @DisplayName("Поиск жанра по ID")
    public void testFindGenreById() {
        Optional<Genre> genreOptional = genreStorage.findById(1);
        assertThat(genreOptional)
                .isPresent()
                .hasValueSatisfying(genre -> {
                    assertThat(genre.getId()).isEqualTo(1);
                    assertThat(genre.getName()).isEqualTo("Комедия");
                });

        Optional<Genre> nonExistentGenre = genreStorage.findById(999);
        assertThat(nonExistentGenre).isEmpty();
    }

    private User createUser(String email, String login, String name, LocalDate birthday) {
        User user = new User();
        user.setEmail(email);
        user.setLogin(login);
        user.setName(name);
        user.setBirthday(birthday);
        return user;
    }

    private Film createFilm(String name, String description, LocalDate releaseDate, int duration, int mpaId, Set<Genre> genres) {
        Film film = new Film();
        film.setName(name);
        film.setDescription(description);
        film.setReleaseDate(releaseDate);
        film.setDuration(duration);
        film.setMpa(new Mpa(mpaId, null));
        if (genres != null) {
            film.getGenres().clear();
            film.getGenres().addAll(genres);
        }
        return film;
    }
}