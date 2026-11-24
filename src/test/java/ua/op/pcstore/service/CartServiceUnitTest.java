package ua.op.pcstore.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpSession;
import ua.op.pcstore.domain.DiscountType;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.domain.PromoCode;
import ua.op.pcstore.dto.CartViewDto;
import ua.op.pcstore.exception.InvalidPromoCodeException;
import ua.op.pcstore.exception.InvalidQuantityException;
import ua.op.pcstore.exception.OutOfStockException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceUnitTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private PromoCodeService promoCodeService;

    @InjectMocks
    private CartService cartService;

    private MockHttpSession session;
    private Product cpu;

    @BeforeEach
    void setUp() {
        session = new MockHttpSession();
        cpu = Product.builder()
                .id(1L)
                .name("AMD Ryzen 7 9800X3D")
                .model("100-000001084")
                .imageUrl("/images/products/amd-ryzen-7-9800x3d.jpg")
                .price(new BigDecimal("20999.00"))
                .stockQuantity(3)
                .active(true)
                .build();
    }

    @Test
    void getCartViewReturnsEmptyWhenNoItems() {
        CartViewDto view = cartService.getCartView(session);

        assertThat(view.items()).isEmpty();
        assertThat(view.totalItemsCount()).isZero();
        assertThat(view.totalAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void addItemUpdateQuantityRemoveAndPromoFlowWorkTogether() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(cpu));
        when(productRepository.findAllByIdIn(List.of(1L).stream().collect(java.util.stream.Collectors.toSet())))
                .thenReturn(List.of(cpu));

        CartViewDto added = cartService.addItem(session, 1L, 1);
        assertThat(added.totalItemsCount()).isEqualTo(1);
        assertThat(added.subtotalAmount()).isEqualByComparingTo("20999.00");

        CartViewDto incremented = cartService.addItem(session, 1L, 1);
        assertThat(incremented.totalItemsCount()).isEqualTo(2);

        CartViewDto updated = cartService.updateQuantity(session, 1L, 3);
        assertThat(updated.totalItemsCount()).isEqualTo(3);

        PromoCode promo = PromoCode.builder()
                .code("TECH10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(new BigDecimal("2000.00"))
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .build();
        when(promoCodeService.validateForPreview("TECH10", new BigDecimal("62997.00"))).thenReturn(promo);

        CartViewDto withPromo = cartService.applyPromoCode(session, "TECH10");
        assertThat(withPromo.promoCode()).isEqualTo("TECH10");
        assertThat(withPromo.discountAmount()).isEqualByComparingTo("6299.70");

        CartViewDto withoutPromo = cartService.removePromoCode(session);
        assertThat(withoutPromo.promoCode()).isNull();

        CartViewDto afterRemove = cartService.removeItem(session, 1L);
        assertThat(afterRemove.items()).isEmpty();
    }

    @Test
    void getCartViewDetectsPriceChangeRemovesInactiveAndWarnsInvalidPromo() {
        CartService.SessionCartState state = cartService.getOrCreateState(session);
        state.getEntries().put(1L, new CartService.SessionCartEntry(1L, 1, new BigDecimal("19000.00")));
        state.getEntries().put(2L, new CartService.SessionCartEntry(2L, 1, new BigDecimal("500.00")));
        state.setPromoCode("BROKEN");

        Product inactive = Product.builder().id(2L).name("Old").price(new BigDecimal("500.00")).stockQuantity(1).active(false).build();
        when(productRepository.findAllByIdIn(state.getEntries().keySet())).thenReturn(List.of(cpu, inactive));
        when(promoCodeService.validateForPreview("BROKEN", new BigDecimal("20999.00")))
                .thenThrow(new InvalidPromoCodeException("Промокод недійсний"));

        CartViewDto view = cartService.getCartView(session);

        assertThat(view.items()).hasSize(1);
        assertThat(view.hasPriceChanges()).isTrue();
        assertThat(view.promoWarning()).isEqualTo("Промокод недійсний");
        assertThat(view.discountAmount()).isEqualByComparingTo("0.00");

        cartService.syncSnapshotPricesToCurrent(session);
        assertThat(state.getEntries().get(1L).getAddedPrice()).isEqualByComparingTo("20999.00");

        cartService.clear(session);
        assertThat(session.getAttribute(CartService.SESSION_CART_ATTR)).isNull();
    }

    @Test
    void addItemUpdateAndPromoRejectInvalidInputs() {
        assertThatThrownBy(() -> cartService.addItem(session, 1L, 0))
                .isInstanceOf(InvalidQuantityException.class);
        assertThatThrownBy(() -> cartService.updateQuantity(session, 1L, 0))
                .isInstanceOf(InvalidQuantityException.class);
        assertThatThrownBy(() -> cartService.updateQuantity(session, 1L, 1))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> cartService.applyPromoCode(session, "TECH10"))
                .isInstanceOf(InvalidPromoCodeException.class);

        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> cartService.addItem(session, 99L, 1))
                .isInstanceOf(ResourceNotFoundException.class);

        when(productRepository.findById(1L)).thenReturn(Optional.of(cpu));
        assertThatThrownBy(() -> cartService.addItem(session, 1L, 4))
                .isInstanceOf(OutOfStockException.class);

        cartService.getOrCreateState(session).getEntries().put(1L, new CartService.SessionCartEntry(1L, 1, cpu.getPrice()));
        assertThatThrownBy(() -> cartService.updateQuantity(session, 1L, 5))
                .isInstanceOf(OutOfStockException.class);
    }
}
