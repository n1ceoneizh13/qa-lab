package dev.sweetshop.api;

import dev.sweetshop.api.ApiModels.CardDto;
import dev.sweetshop.card.CardService;
import dev.sweetshop.user.ShopUserDetails;
import dev.sweetshop.user.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/cards")
public class CardApiController {

    private final CardService cardService;
    private final UserService userService;

    public CardApiController(CardService cardService, UserService userService) {
        this.cardService = cardService;
        this.userService = userService;
    }

    @GetMapping
    public List<CardDto> cards(@AuthenticationPrincipal ShopUserDetails principal) {
        return cardService.findByUser(userService.reference(principal.id())).stream()
                .map(CardDto::from)
                .toList();
    }
}
