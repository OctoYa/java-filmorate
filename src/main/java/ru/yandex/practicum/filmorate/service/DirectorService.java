package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.director.DirectorStorage;

import java.util.Collection;

@Slf4j
@Service
@Transactional(readOnly = true)
public class DirectorService {
    private final DirectorStorage directorStorage;

    public DirectorService(@Qualifier("directorDbStorage") DirectorStorage directorStorage) {
        this.directorStorage = directorStorage;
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

    public Collection<Director> getAllDirectors() {
        return directorStorage.getAllDirectors();
    }

    public Director getDirectorById(Long directorId) {
        return directorStorage.getDirectorById(directorId)
                .orElseThrow(() -> {
                    log.warn("Режиссер с id={} не найден", directorId);
                    return new NotFoundException("Режиссер c id = " + directorId + " не найден");
                });
    }

    @Transactional
    public Director createDirector(Director director) {
        Director createDirector = directorStorage.createDirector(director);
        log.info("Добавлен новый режиссер: id={}, name='{}'", createDirector.getId(), createDirector.getName());
        return createDirector;
    }

    @Transactional
    public Director updateDirector(Director newDirector) {
        if (newDirector.getId() == null) {
            log.warn("Ошибка валидации при обновлении режиссера: не указан id");
            throw new ValidationException("Id режиссера должен быть указан");
        }

        getDirectorById(newDirector.getId());
        Director updateDirector = directorStorage.updateDirector(newDirector);
        log.info("Обновлне режиссер id={}, name='{}'", updateDirector.getId(), updateDirector.getName());
        return updateDirector;
    }

    @Transactional
    public void deleteDirector(Long directorId) {
        Director director = getDirectorById(directorId);
        directorStorage.deleteDirector(directorId);
        log.info("Удален режиссер id={}, name='{}'", directorId, director.getName());
    }
}
