package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Collection;
import java.util.List;

@Service
@Slf4j
public class UserService {
    private final UserStorage userStorage;

    @Autowired
    public UserService(@Qualifier("userDbStorage") UserStorage userStorage) {
        this.userStorage = userStorage;
    }

    public User findById(Long id) {
        return userStorage.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + id + " не найден"));
    }

    @Transactional
    public void addFriend(Long userId, Long friendId) {
        if (userId.equals(friendId)) {
            log.warn("Пользователь id={} попытался добавить самого себя в друзья", userId);
            throw new ValidationException("Нельзя добавить самого себя в друзья");
        }

        findById(userId);
        findById(friendId);

        userStorage.addFriend(userId, friendId);
        log.info("Пользователь id={} добавил в друзья пользователя id={}", userId, friendId);
    }

    @Transactional
    public void removeFriend(Long userId, Long friendId) {
        findById(userId);
        findById(friendId);

        userStorage.removeFriend(userId, friendId);
        log.info("Пользователь id={} удалил из друзей пользователя id={}", userId, friendId);
    }

    public List<User> getFriends(Long userId) {
        findById(userId);
        return userStorage.getFriends(userId);
    }

    public List<User> getCommonFriends(Long userId, Long otherId) {
        findById(userId);
        findById(otherId);
        return userStorage.getCommonFriends(userId, otherId);
    }

    public Collection<User> findAll() {
        return userStorage.findAll();
    }

    @Transactional
    public User create(User user) {
        validateUser(user);
        User createdUser = userStorage.create(user);
        log.info("Добавлен новый пользователь: id={}, login={}, email={}",
                createdUser.getId(), createdUser.getLogin(), createdUser.getEmail());
        return createdUser;
    }

    @Transactional
    public User update(User newUser) {
        if (newUser.getId() == null) {
            log.warn("Ошибка валидации при обновлении пользователя: не указан id");
            throw new ValidationException("Id должен быть указан");
        }

        findById(newUser.getId());
        validateUser(newUser);

        User updatedUser = userStorage.update(newUser);
        log.info("Обновлён пользователь с id={}: {}", updatedUser.getId(), updatedUser);
        return updatedUser;
    }

    private void validateUser(User user) {
        if (user.getLogin().contains(" ")) {
            log.warn("Ошибка валидации пользователя: логин '{}' содержит пробелы", user.getLogin());
            throw new ValidationException("Логин не может содержать пробелы");
        }

        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
            log.debug("Имя пользователя не указано, в качестве имени установлен логин: {}", user.getLogin());
        }
    }
}