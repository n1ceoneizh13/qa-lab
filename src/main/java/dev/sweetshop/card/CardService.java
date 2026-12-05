package dev.sweetshop.card;

import dev.sweetshop.ShopException;
import dev.sweetshop.user.UserAccount;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class CardService {

    private final CardRepository cards;

    public CardService(CardRepository cards) {
        this.cards = cards;
    }

    @Transactional(readOnly = true)
    public List<Card> findByUser(UserAccount user) {
        return cards.findByUserOrderByIdAsc(user);
    }

    @Transactional(readOnly = true)
    public List<Card> findAll() {
        return cards.findAllByOrderByIdAsc();
    }

    /** Новому аккаунту выдаётся демо-карта, чтобы можно было сразу пройти оплату. */
    @Transactional
    public Card openDemoCard(UserAccount user) {
        String holder = user.getDisplayName() == null
                ? user.getUsername().toUpperCase()
                : user.getDisplayName().toUpperCase();
        return cards.save(new Card(user, CardBrand.MIR, "0001", holder, new BigDecimal("1000.00")));
    }

    @Transactional
    public Card topUp(Long cardId, BigDecimal amount) {
        Card card = cards.findByIdForUpdate(cardId)
                .orElseThrow(() -> new ShopException(HttpStatus.NOT_FOUND, "Карта не найдена"));
        card.topUp(amount);
        return card;
    }
}
