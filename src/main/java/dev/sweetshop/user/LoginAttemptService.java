package dev.sweetshop.user;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Простая защита от перебора пароля: после 5 неудач логин блокируется на 15 минут.
 * Состояние хранится в памяти — для одного инстанса демо этого достаточно.
 */
@Component
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        attempts.remove(key(event.getAuthentication().getName()));
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        if (event.getException() instanceof BadCredentialsException) {
            String key = key(event.getAuthentication().getName());
            attempts.compute(key, (ignored, previous) -> previous == null
                    ? new Attempt(1, Instant.now())
                    : new Attempt(previous.count() + 1, Instant.now()));
        }
    }

    public boolean isBlocked(String username) {
        Attempt attempt = attempts.get(key(username));
        if (attempt == null || attempt.count() < MAX_ATTEMPTS) {
            return false;
        }
        if (attempt.lastFailure().plus(LOCK_TIME).isBefore(Instant.now())) {
            attempts.remove(key(username));
            return false;
        }
        return true;
    }

    private String key(String username) {
        return username == null ? "" : username.toLowerCase(Locale.ROOT);
    }

    private record Attempt(int count, Instant lastFailure) {
    }
}
