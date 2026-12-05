package dev.sweetshop.web;

import dev.sweetshop.ShopException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

/** Ошибки бизнес-логики на страницах: 404 вместо 500 и понятный текст. */
@ControllerAdvice(basePackages = "dev.sweetshop.web")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebExceptionHandler {

    @ExceptionHandler(ShopException.class)
    public String handleShopException(ShopException exception, Model model, HttpServletResponse response) {
        response.setStatus(exception.getStatus().value());
        model.addAttribute("status", exception.getStatus().value());
        model.addAttribute("error", exception.getMessage());
        return "error";
    }
}
