package dev.sweetshop.card;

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

import java.math.BigDecimal;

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

    protected Card() {
    }

    public Card(UserAccount user, CardBrand brand, String last4, String holder, BigDecimal balance) {
        this.user = user;
        this.brand = brand;
        this.last4 = last4;
        this.holder = holder;
        this.balance = balance;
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

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public String getMaskedNumber() {
        return "•••• " + last4;
    }
}
