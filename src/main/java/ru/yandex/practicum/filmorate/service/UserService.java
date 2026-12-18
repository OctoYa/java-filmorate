package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserService {

    private final UserStorage userStorage;

    @Autowired
    public UserService(UserStorage userStorage) {
        this.userStorage = userStorage;
    }

    public Collection<User> findAll() {
        return userStorage.findAll();
    }

    public User findById(Long id) {
        return userStorage.findById(id)
                .orElseThrow(() -> {
                    log.warn("Пользователь с id={} не найден", id);
                    return new NotFoundException("Пользователь с id = " + id + " не найден");
                });
    }

    public User create(User user) {
        validateUser(user);
        User createdUser = userStorage.create(user);
        log.info("Добавлен новый пользователь: id={}, login={}, email={}",
                createdUser.getId(), createdUser.getLogin(), createdUser.getEmail());
        return createdUser;
    }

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

    public void addFriend(Long userId, Long friendId) {

        if (userId.equals(friendId)) {
            log.warn("Пользователь id={} попытался добавить самого себя в друзья", userId);
            throw new ValidationException("Нельзя добавить самого себя в друзья");
        }

        User user = findById(userId);
        User friend = findById(friendId);

        user.getFriends().add(friendId);
        friend.getFriends().add(userId);
        log.info("Пользователи id={} и id={} теперь друзья", userId, friendId);
    }

    public void removeFriend(Long userId, Long friendId) {
        User user = findById(userId);
        User friend = findById(friendId);

        user.getFriends().remove(friendId);
        friend.getFriends().remove(userId);
        log.info("Пользователи id={} и id={} удалены из друзей", userId, friendId);
    }

    public List<User> getFriends(Long userId) {
        User user = findById(userId);
        log.debug("Запрос списка друзей для пользователя id={}, найдено друзей: {}", userId, user.getFriends().size());
        return user.getFriends().stream()
                .map(this::findById)
                .collect(Collectors.toList());
    }

    public List<User> getCommonFriends(Long userId, Long otherId) {
        User user = findById(userId);
        User otherUser = findById(otherId);
        Set<Long> otherFriends = otherUser.getFriends();

        List<User> common = user.getFriends().stream()
                .filter(otherFriends::contains)
                .map(this::findById)
                .collect(Collectors.toList());

        log.debug("Поиск общих друзей для id={} и id={}: найдено {} совпадений", userId, otherId, common.size());
        return common;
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
