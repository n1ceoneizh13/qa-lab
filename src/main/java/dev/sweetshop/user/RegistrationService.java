package dev.sweetshop.user;

import dev.sweetshop.card.CardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Регистрация и выдача демо-карты в одной транзакции. */
@Service
public class RegistrationService {

    private final UserService users;
    private final CardService cards;

    public RegistrationService(UserService users, CardService cards) {
        this.users = users;
        this.cards = cards;
    }

    @Transactional
    public UserAccount register(String username, String password, String displayName) {
        UserAccount account = users.register(username, password, displayName);
        cards.openDemoCard(account);
        return account;
    }
}
