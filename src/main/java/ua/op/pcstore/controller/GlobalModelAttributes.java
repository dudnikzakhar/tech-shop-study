package ua.op.pcstore.controller;

import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import ua.op.pcstore.service.CartService;

@ControllerAdvice
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private final CartService cartService;

    @ModelAttribute("headerCartCount")
    public int headerCartCount(HttpSession session) {
        CartService.SessionCartState state = cartService.getOrCreateState(session);
        return state.getEntries().values().stream()
                .mapToInt(CartService.SessionCartEntry::getQuantity)
                .sum();
    }
}
