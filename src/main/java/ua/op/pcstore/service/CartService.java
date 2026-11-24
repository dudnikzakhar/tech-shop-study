package ua.op.pcstore.service;

import jakarta.servlet.http.HttpSession;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.domain.PromoCode;
import ua.op.pcstore.dto.CartItemViewDto;
import ua.op.pcstore.dto.CartViewDto;
import ua.op.pcstore.exception.InvalidPromoCodeException;
import ua.op.pcstore.exception.InvalidQuantityException;
import ua.op.pcstore.exception.OutOfStockException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.ProductRepository;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CartService {

    public static final String SESSION_CART_ATTR = "PCSTORE_SHOPPING_CART";

    private final ProductRepository productRepository;
    private final PromoCodeService promoCodeService;

    @Data
    public static class SessionCartEntry implements Serializable {
        private Long productId;
        private int quantity;
        private BigDecimal addedPrice;

        public SessionCartEntry(Long productId, int quantity, BigDecimal addedPrice) {
            this.productId = productId;
            this.quantity = quantity;
            this.addedPrice = addedPrice;
        }
    }

    @Data
    public static class SessionCartState implements Serializable {
        private Map<Long, SessionCartEntry> entries = new LinkedHashMap<>();
        private String promoCode;
    }

    @Transactional(readOnly = true)
    public CartViewDto getCartView(HttpSession session) {
        SessionCartState state = getOrCreateState(session);
        if (state.getEntries().isEmpty()) {
            return new CartViewDto(List.of(), 0, BigDecimal.ZERO, null, BigDecimal.ZERO, BigDecimal.ZERO, false, null);
        }

        Map<Long, Product> productsById = productRepository.findAllByIdIn(state.getEntries().keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<CartItemViewDto> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalCount = 0;
        boolean hasPriceChanges = false;

        Iterator<Map.Entry<Long, SessionCartEntry>> it = state.getEntries().entrySet().iterator();
        while (it.hasNext()) {
            SessionCartEntry entry = it.next().getValue();
            Product product = productsById.get(entry.getProductId());
            if (product == null || !product.isActive()) {
                it.remove();
                continue;
            }
            boolean priceChanged = product.getPrice().compareTo(entry.getAddedPrice()) != 0;
            if (priceChanged) {
                hasPriceChanges = true;
            }
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(entry.getQuantity()));
            subtotal = subtotal.add(lineTotal);
            totalCount += entry.getQuantity();

            items.add(new CartItemViewDto(
                    product.getId(),
                    product.getName(),
                    product.getModel(),
                    product.getImageUrl(),
                    product.getPrice(),
                    entry.getAddedPrice(),
                    priceChanged,
                    entry.getQuantity(),
                    product.getStockQuantity(),
                    lineTotal
            ));
        }

        BigDecimal discount = BigDecimal.ZERO;
        String activePromo = state.getPromoCode();
        String promoWarning = null;
        if (activePromo != null && !items.isEmpty()) {
            try {
                PromoCode promo = promoCodeService.validateForPreview(activePromo, subtotal);
                discount = promo.calculateDiscount(subtotal);
                activePromo = promo.getCode();
            } catch (InvalidPromoCodeException ex) {
                promoWarning = ex.getMessage();
                discount = BigDecimal.ZERO;
            }
        } else {
            state.setPromoCode(null);
            activePromo = null;
        }

        BigDecimal total = subtotal.subtract(discount).max(BigDecimal.ZERO);
        return new CartViewDto(items, totalCount, subtotal, activePromo, discount, total, hasPriceChanges, promoWarning);
    }

    @Transactional(readOnly = true)
    public CartViewDto addItem(HttpSession session, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new InvalidQuantityException("Кількість товару має бути більшою за 0");
        }
        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + productId + " не знайдено або недоступний"));

        SessionCartState state = getOrCreateState(session);
        SessionCartEntry existing = state.getEntries().get(productId);
        int newQty = (existing == null ? 0 : existing.getQuantity()) + quantity;

        if (product.getStockQuantity() < newQty) {
            throw new OutOfStockException(product.getId(), product.getName(), newQty, product.getStockQuantity());
        }

        if (existing == null) {
            state.getEntries().put(productId, new SessionCartEntry(productId, newQty, product.getPrice()));
        } else {
            existing.setQuantity(newQty);
        }
        session.setAttribute(SESSION_CART_ATTR, state);
        return getCartView(session);
    }

    @Transactional(readOnly = true)
    public CartViewDto updateQuantity(HttpSession session, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new InvalidQuantityException("Кількість товару має бути не менше 1");
        }
        SessionCartState state = getOrCreateState(session);
        SessionCartEntry entry = state.getEntries().get(productId);
        if (entry == null) {
            throw new ResourceNotFoundException("Позицію не знайдено у кошику");
        }

        Product product = productRepository.findById(productId)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + productId + " недоступний"));

        if (product.getStockQuantity() < quantity) {
            throw new OutOfStockException(product.getId(), product.getName(), quantity, product.getStockQuantity());
        }

        entry.setQuantity(quantity);
        session.setAttribute(SESSION_CART_ATTR, state);
        return getCartView(session);
    }

    @Transactional(readOnly = true)
    public CartViewDto removeItem(HttpSession session, Long productId) {
        SessionCartState state = getOrCreateState(session);
        state.getEntries().remove(productId);
        if (state.getEntries().isEmpty()) {
            state.setPromoCode(null);
        }
        session.setAttribute(SESSION_CART_ATTR, state);
        return getCartView(session);
    }

    @Transactional(readOnly = true)
    public CartViewDto applyPromoCode(HttpSession session, String rawCode) {
        CartViewDto current = getCartView(session);
        if (current.items().isEmpty()) {
            throw new InvalidPromoCodeException("Спочатку додайте товари до кошика");
        }
        PromoCode promo = promoCodeService.validateForPreview(rawCode, current.subtotalAmount());
        SessionCartState state = getOrCreateState(session);
        state.setPromoCode(promo.getCode());
        session.setAttribute(SESSION_CART_ATTR, state);
        return getCartView(session);
    }

    @Transactional(readOnly = true)
    public CartViewDto removePromoCode(HttpSession session) {
        SessionCartState state = getOrCreateState(session);
        state.setPromoCode(null);
        session.setAttribute(SESSION_CART_ATTR, state);
        return getCartView(session);
    }

    @Transactional(readOnly = true)
    public void syncSnapshotPricesToCurrent(HttpSession session) {
        SessionCartState state = getOrCreateState(session);
        if (state.getEntries().isEmpty()) {
            return;
        }
        Map<Long, Product> productsById = productRepository.findAllByIdIn(state.getEntries().keySet()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (SessionCartEntry entry : state.getEntries().values()) {
            Product p = productsById.get(entry.getProductId());
            if (p != null) {
                entry.setAddedPrice(p.getPrice());
            }
        }
        session.setAttribute(SESSION_CART_ATTR, state);
    }

    public SessionCartState getOrCreateState(HttpSession session) {
        Object attr = session.getAttribute(SESSION_CART_ATTR);
        if (attr instanceof SessionCartState existing) {
            return existing;
        }
        SessionCartState fresh = new SessionCartState();
        session.setAttribute(SESSION_CART_ATTR, fresh);
        return fresh;
    }

    public void clear(HttpSession session) {
        session.removeAttribute(SESSION_CART_ATTR);
    }
}
