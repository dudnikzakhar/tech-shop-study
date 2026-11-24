package ua.op.pcstore.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ua.op.pcstore.config.CustomUserDetails;
import ua.op.pcstore.config.SecurityConfig;
import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.PaymentStatus;
import ua.op.pcstore.domain.Role;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.dto.CartItemViewDto;
import ua.op.pcstore.dto.CartViewDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.dto.ProductDetailDto;
import ua.op.pcstore.exception.InvalidOrderStatusException;
import ua.op.pcstore.exception.OutOfStockException;
import ua.op.pcstore.exception.PriceChangedException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.service.CartService;
import ua.op.pcstore.service.CatalogService;
import ua.op.pcstore.service.OrderService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({CartController.class, OrderController.class, CatalogController.class, CustomErrorController.class})
@Import(SecurityConfig.class)
class CartOrderAndCatalogWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartService cartService;
    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private CatalogService catalogService;

    private CustomUserDetails clientPrincipal;
    private CartViewDto emptyCart;
    private CartViewDto filledCart;
    private OrderDetailDto sampleOrder;

    @BeforeEach
    void setUp() {
        when(cartService.getOrCreateState(any())).thenReturn(new CartService.SessionCartState());

        clientPrincipal = new CustomUserDetails(User.builder()
                .id(10L).name("Олена").email("olena@pcstore.local").passwordHash("h").role(Role.CLIENT).build());

        emptyCart = new CartViewDto(List.of(), 0, BigDecimal.ZERO, null, BigDecimal.ZERO, BigDecimal.ZERO, false, null);
        CartItemViewDto item = new CartItemViewDto(
                1L, "Ryzen 7", "100-1", "/images/cpu.svg",
                new BigDecimal("14499.00"), new BigDecimal("14499.00"),
                false, 1, 4, new BigDecimal("14499.00")
        );
        filledCart = new CartViewDto(List.of(item), 1, new BigDecimal("14499.00"), null, BigDecimal.ZERO, new BigDecimal("14499.00"), false, null);

        sampleOrder = new OrderDetailDto(
                55L, "PC-2026-0055", "Олена", "olena@pcstore.local",
                OrderStatus.NEW, OrderStatus.NEW.getLabelUk(),
                PaymentStatus.UNPAID, PaymentStatus.UNPAID.getLabelUk(),
                new BigDecimal("14499.00"), BigDecimal.ZERO, new BigDecimal("14499.00"),
                null, "м. Одеса, вул. Тест, 1", "+380671234567", null,
                LocalDateTime.now(), LocalDateTime.now(), true, true, List.of()
        );
    }

    @Test
    void catalogAndErrorEndpointsRenderExpectedViews() throws Exception {
        when(catalogService.getFeaturedProducts()).thenReturn(List.of());
        when(catalogService.getAllCategories()).thenReturn(List.of());
        when(catalogService.getAllManufacturers()).thenReturn(List.of());
        when(catalogService.searchCatalog(any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));

        mockMvc.perform(get("/catalog"))
                .andExpect(status().isOk())
                .andExpect(view().name("catalog"));

        ProductDetailDto detail = new ProductDetailDto(
                1L, "Ryzen 7", "100-1", 1L, "CPU", "cpu", 1L, "AMD",
                "Desc", "/images/cpu.svg", Map.of("Сокет", "AM5"),
                new BigDecimal("14499.00"), null, 4, true, true, 0L
        );
        when(catalogService.getActiveProductDetail(1L)).thenReturn(detail);
        mockMvc.perform(get("/products/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("product"));

        when(catalogService.getActiveProductDetail(404L))
                .thenThrow(new ResourceNotFoundException("Товар не знайдено"));
        mockMvc.perform(get("/products/404"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error/error"));

        mockMvc.perform(get("/error/403"))
                .andExpect(status().isOk())
                .andExpect(view().name("error/error"));
    }

    @Test
    void cartEndpointsHandlePageAndRestOperations() throws Exception {
        when(cartService.getCartView(any())).thenReturn(filledCart);
        when(cartService.addItem(any(), eq(1L), eq(1))).thenReturn(filledCart);
        when(cartService.updateQuantity(any(), eq(1L), eq(2))).thenReturn(filledCart);
        when(cartService.removeItem(any(), eq(1L))).thenReturn(emptyCart);
        when(cartService.applyPromoCode(any(), eq("TECH10"))).thenReturn(filledCart);
        when(cartService.removePromoCode(any())).thenReturn(filledCart);

        mockMvc.perform(get("/cart"))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"));

        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItemsCount").value(1));

        mockMvc.perform(post("/api/cart/items")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":1,\"quantity\":1}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/cart/items/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/cart/items/1")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_QUANTITY"));

        mockMvc.perform(delete("/api/cart/items/1").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItemsCount").value(0));

        mockMvc.perform(post("/api/cart/promo")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"TECH10\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/cart/promo").with(csrf()))
                .andExpect(status().isOk());
    }

    @Test
    void orderWebAndApiFlowsWorkIncludingErrorBranches() throws Exception {
        mockMvc.perform(get("/checkout"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        when(cartService.getCartView(any())).thenReturn(emptyCart);
        mockMvc.perform(get("/checkout").with(user(clientPrincipal)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        when(cartService.getCartView(any())).thenReturn(filledCart);
        mockMvc.perform(get("/checkout").with(user(clientPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("checkout"));

        mockMvc.perform(post("/checkout")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .param("idempotencyKey", "")
                        .param("shippingAddress", "12")
                        .param("customerPhone", "bad"))
                .andExpect(status().isOk())
                .andExpect(view().name("checkout"));

        when(orderService.placeOrder(eq(10L), any(), any(), any())).thenReturn(sampleOrder);
        mockMvc.perform(post("/checkout")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .param("idempotencyKey", "k-web-1")
                        .param("shippingAddress", "м. Одеса, вул. Тест, 1")
                        .param("customerPhone", "+380671234567"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"));

        when(orderService.placeOrder(eq(10L), any(), any(), any()))
                .thenThrow(new PriceChangedException(List.of(
                        new PriceChangedException.PriceChangeDetail(1L, "Ryzen 7", new BigDecimal("14000"), new BigDecimal("14499"))
                )));
        mockMvc.perform(post("/checkout")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .param("idempotencyKey", "k-web-2")
                        .param("shippingAddress", "м. Одеса, вул. Тест, 1")
                        .param("customerPhone", "+380671234567"))
                .andExpect(status().isOk())
                .andExpect(view().name("checkout"))
                .andExpect(model().attributeExists("priceChanges", "errorMessage"));

        when(orderService.placeOrder(eq(10L), any(), any(), any()))
                .thenThrow(new OutOfStockException(1L, "Ryzen 7", 2, 1));
        mockMvc.perform(post("/checkout")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .param("idempotencyKey", "k-web-3")
                        .param("shippingAddress", "м. Одеса, вул. Тест, 1")
                        .param("customerPhone", "+380671234567"))
                .andExpect(status().isOk())
                .andExpect(view().name("checkout"))
                .andExpect(model().attributeExists("errorMessage"));

        when(orderService.getUserOrders(10L, 0, 10)).thenReturn(new PageImpl<>(List.of()));
        mockMvc.perform(get("/orders").with(user(clientPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("orders"));

        when(orderService.getOrderDetail(55L, 10L, false)).thenReturn(sampleOrder);
        mockMvc.perform(get("/orders/55").with(user(clientPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("order-detail"));

        when(orderService.cancelOrder(55L, 10L, false)).thenReturn(sampleOrder);
        mockMvc.perform(post("/orders/55/cancel").with(user(clientPrincipal)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"))
                .andExpect(flash().attributeExists("successMessage"));

        when(orderService.cancelOrder(55L, 10L, false)).thenThrow(new InvalidOrderStatusException("Denied"));
        mockMvc.perform(post("/orders/55/cancel").with(user(clientPrincipal)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"))
                .andExpect(flash().attributeExists("errorMessage"));

        when(orderService.simulatePayment(55L, 10L)).thenReturn(sampleOrder);
        mockMvc.perform(post("/orders/55/simulate-payment").with(user(clientPrincipal)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"))
                .andExpect(flash().attributeExists("successMessage"));

        when(orderService.simulatePayment(55L, 10L)).thenThrow(new InvalidOrderStatusException("Closed"));
        mockMvc.perform(post("/orders/55/simulate-payment").with(user(clientPrincipal)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"))
                .andExpect(flash().attributeExists("errorMessage"));

        when(orderService.placeOrder(eq(10L), any(), any(), any()))
                .thenThrow(new OptimisticLockingFailureException("Conflict"));
        mockMvc.perform(post("/api/orders")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"k-api-1\",\"shippingAddress\":\"м. Одеса, вул. Тест, 1\",\"customerPhone\":\"+380671234567\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONCURRENT_MODIFICATION"));

        when(orderService.placeOrder(eq(10L), any(), any(), any()))
                .thenThrow(new RuntimeException("Boom"));
        mockMvc.perform(post("/api/orders")
                        .with(user(clientPrincipal))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"k-api-2\",\"shippingAddress\":\"м. Одеса, вул. Тест, 1\",\"customerPhone\":\"+380671234567\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
    }
}
