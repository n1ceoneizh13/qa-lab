package dev.sweetshop;

import org.springframework.http.HttpStatus;

/**
 * Ошибка бизнес-логики, которую можно показать пользователю как есть.
 * HTTP-статус определяет, как её отдаст REST API.
 */
public class ShopException extends RuntimeException {

    private final HttpStatus status;

    public ShopException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
