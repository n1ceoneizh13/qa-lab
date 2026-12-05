package dev.sweetshop.user;

import dev.sweetshop.ShopException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByUsername(String username) {
        return users.findByUsername(username);
    }

    @Transactional(readOnly = true)
    public UserAccount require(String username) {
        return users.findByUsername(username)
                .orElseThrow(() -> new ShopException(HttpStatus.UNAUTHORIZED, "Пользователь не найден"));
    }

    /** Ссылка на сущность без SELECT: нужен только id для FK и запросов. */
    @Transactional(readOnly = true)
    public UserAccount reference(Long id) {
        return users.getReferenceById(id);
    }

    @Transactional(readOnly = true)
    public List<UserAccount> findAll() {
        return users.findAllByOrderByIdAsc();
    }

    @Transactional
    public UserAccount register(String rawUsername, String rawPassword, String rawDisplayName) {
        String username = rawUsername == null ? "" : rawUsername.trim().toLowerCase();
        if (!username.matches("[a-z0-9_.-]{3,30}")) {
            throw new ShopException(HttpStatus.BAD_REQUEST,
                    "Логин: 3–30 символов, латиница, цифры, точка, дефис или подчёркивание");
        }
        if (rawPassword == null || rawPassword.length() < 6) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Пароль должен быть не короче 6 символов");
        }
        if (users.existsByUsername(username)) {
            throw new ShopException(HttpStatus.CONFLICT, "Такой логин уже занят");
        }

        String displayName = rawDisplayName == null || rawDisplayName.isBlank()
                ? username
                : rawDisplayName.trim();

        UserAccount account = new UserAccount(
                username,
                passwordEncoder.encode(rawPassword),
                displayName,
                Role.USER
        );

        try {
            return users.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            // Параллельная регистрация того же логина: уникальный индекс сработал раньше проверки.
            throw new ShopException(HttpStatus.CONFLICT, "Такой логин уже занят");
        }
    }
}
