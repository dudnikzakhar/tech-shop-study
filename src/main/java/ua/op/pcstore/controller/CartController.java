package ua.op.pcstore.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ua.op.pcstore.dto.CartItemRequestDto;
import ua.op.pcstore.dto.CartPromoRequestDto;
import ua.op.pcstore.dto.CartViewDto;
import ua.op.pcstore.exception.InvalidQuantityException;
import ua.op.pcstore.service.CartService;

import java.util.Map;

@Controller
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping("/cart")
    public String cartPage(HttpSession session, Model model) {
        model.addAttribute("cart", cartService.getCartView(session));
        return "cart";
    }

    @GetMapping("/api/cart")
    @ResponseBody
    public ResponseEntity<CartViewDto> getCartApi(HttpSession session) {
        return ResponseEntity.ok(cartService.getCartView(session));
    }

    @PostMapping("/api/cart/items")
    @ResponseBody
    public ResponseEntity<CartViewDto> addItemApi(
            @Valid @RequestBody CartItemRequestDto request,
            HttpSession session
    ) {
        CartViewDto updated = cartService.addItem(session, request.getProductId(), request.getQuantity());
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/api/cart/items/{productId}")
    @ResponseBody
    public ResponseEntity<CartViewDto> updateQuantityApi(
            @PathVariable Long productId,
            @RequestBody Map<String, Integer> payload,
            HttpSession session
    ) {
        Integer quantity = payload.get("quantity");
        if (quantity == null) {
            throw new InvalidQuantityException("Вкажіть кількість товару");
        }
        CartViewDto updated = cartService.updateQuantity(session, productId, quantity);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/api/cart/items/{productId}")
    @ResponseBody
    public ResponseEntity<CartViewDto> removeItemApi(
            @PathVariable Long productId,
            HttpSession session
    ) {
        return ResponseEntity.ok(cartService.removeItem(session, productId));
    }

    @PostMapping("/api/cart/promo")
    @ResponseBody
    public ResponseEntity<CartViewDto> applyPromoApi(
            @Valid @RequestBody CartPromoRequestDto request,
            HttpSession session
    ) {
        return ResponseEntity.ok(cartService.applyPromoCode(session, request.getCode()));
    }

    @DeleteMapping("/api/cart/promo")
    @ResponseBody
    public ResponseEntity<CartViewDto> removePromoApi(HttpSession session) {
        return ResponseEntity.ok(cartService.removePromoCode(session));
    }
}
