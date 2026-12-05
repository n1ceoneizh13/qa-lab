package dev.sweetshop.card;

import dev.sweetshop.ShopException;
import dev.sweetshop.user.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardBrand brand;

    @Column(name = "last_four", nullable = false, length = 4)
    private String last4;

    @Column(nullable = false, length = 80)
    private String holder;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal balance;

    @Version
    @Column(nullable = false)
    private long version;

    protected Card() {
    }

    public Card(UserAccount user, CardBrand brand, String last4, String holder, BigDecimal balance) {
        this.user = user;
        this.brand = brand;
        this.last4 = last4;
        this.holder = holder;
        this.balance = balance.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public UserAccount getUser() {
        return user;
    }

    public CardBrand getBrand() {
        return brand;
    }

    public String getLast4() {
        return last4;
    }

    public String getHolder() {
        return holder;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public String getMaskedNumber() {
        return "•••• " + last4;
    }

    /** Списывает сумму, если средств достаточно. */
    public void withdraw(BigDecimal amount) {
        requirePositive(amount);
        if (balance.compareTo(amount) < 0) {
            throw new ShopException(HttpStatus.CONFLICT,
                    "Недостаточно средств: на карте " + money(balance) + " ₽, нужно " + money(amount) + " ₽");
        }
        this.balance = balance.subtract(amount).setScale(2, RoundingMode.HALF_UP);
    }

    /** Возврат денег при отмене заказа или пополнение из админки. */
    public void topUp(BigDecimal amount) {
        requirePositive(amount);
        this.balance = balance.add(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private void requirePositive(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ShopException(HttpStatus.BAD_REQUEST, "Сумма должна быть больше нуля");
        }
    }

    private String money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
