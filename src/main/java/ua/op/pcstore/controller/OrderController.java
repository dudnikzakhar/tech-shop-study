package ua.op.pcstore.controller;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.op.pcstore.config.CustomUserDetails;
import ua.op.pcstore.dto.CartViewDto;
import ua.op.pcstore.dto.CheckoutRequestDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.exception.DomainException;
import ua.op.pcstore.exception.PriceChangedException;
import ua.op.pcstore.service.CartService;
import ua.op.pcstore.service.OrderService;

import java.util.UUID;

@Controller
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    @GetMapping("/checkout")
    public String checkoutPage(HttpSession session, Model model) {
        CartViewDto cart = cartService.getCartView(session);
        if (cart.items().isEmpty()) {
            return "redirect:/cart";
        }
        CheckoutRequestDto form = new CheckoutRequestDto();
        form.setIdempotencyKey(UUID.randomUUID().toString());

        model.addAttribute("cart", cart);
        model.addAttribute("checkoutForm", form);
        return "checkout";
    }

    @PostMapping("/checkout")
    public String placeOrderWeb(
            @Valid @ModelAttribute("checkoutForm") CheckoutRequestDto form,
            BindingResult bindingResult,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("cart", cartService.getCartView(session));
            return "checkout";
        }

        CartService.SessionCartState cartState = cartService.getOrCreateState(session);
        try {
            OrderDetailDto created = orderService.placeOrder(
                    principal.getId(),
                    form,
                    cartState.getEntries(),
                    cartState.getPromoCode()
            );
            cartService.clear(session);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Замовлення " + created.orderNumber() + " успішно оформлено!");
            return "redirect:/orders/" + created.id();
        } catch (PriceChangedException ex) {
            cartService.syncSnapshotPricesToCurrent(session);
            form.setConfirmPriceChange(true);
            form.setIdempotencyKey(UUID.randomUUID().toString());
            model.addAttribute("cart", cartService.getCartView(session));
            model.addAttribute("priceChanges", ex.getChanges());
            model.addAttribute("errorMessage", ex.getMessage());
            return "checkout";
        } catch (DomainException ex) {
            model.addAttribute("cart", cartService.getCartView(session));
            model.addAttribute("errorMessage", ex.getMessage());
            return "checkout";
        }
    }

    @PostMapping("/api/orders")
    @ResponseBody
    public ResponseEntity<OrderDetailDto> placeOrderApi(
            @Valid @RequestBody CheckoutRequestDto request,
            @AuthenticationPrincipal CustomUserDetails principal,
            HttpSession session
    ) {
        CartService.SessionCartState cartState = cartService.getOrCreateState(session);
        try {
            OrderDetailDto created = orderService.placeOrder(
                    principal.getId(),
                    request,
                    cartState.getEntries(),
                    cartState.getPromoCode()
            );
            cartService.clear(session);
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (PriceChangedException ex) {
            cartService.syncSnapshotPricesToCurrent(session);
            throw ex;
        }
    }

    @GetMapping("/orders")
    public String myOrders(
            @RequestParam(defaultValue = "0") int page,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        model.addAttribute("ordersPage", orderService.getUserOrders(principal.getId(), page, 10));
        return "orders";
    }

    @GetMapping("/orders/{id}")
    public String orderDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model
    ) {
        OrderDetailDto order = orderService.getOrderDetail(id, principal.getId(), principal.isAdmin());
        model.addAttribute("order", order);
        return "order-detail";
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancelOrder(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            orderService.cancelOrder(id, principal.getId(), principal.isAdmin());
            redirectAttributes.addFlashAttribute("successMessage", "Замовлення скасовано, залишки повернуто на склад.");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/simulate-payment")
    public String simulatePayment(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            orderService.simulatePayment(id, principal.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Оплату успішно змодельовано у навчальній пісочниці (реальні кошти не списувалися).");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/orders/" + id;
    }
}
