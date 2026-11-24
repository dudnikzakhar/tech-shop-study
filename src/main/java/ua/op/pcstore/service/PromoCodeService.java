package ua.op.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.op.pcstore.domain.DiscountType;
import ua.op.pcstore.domain.PromoCode;
import ua.op.pcstore.dto.PromoCodeDto;
import ua.op.pcstore.dto.PromoCodeFormDto;
import ua.op.pcstore.exception.InvalidPromoCodeException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.PromoCodeRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class PromoCodeService {

    private final PromoCodeRepository promoCodeRepository;

    @Transactional(readOnly = true)
    public PromoCode validateForPreview(String rawCode, BigDecimal subtotal) {
        PromoCode promo = promoCodeRepository.findByCodeIgnoreCase(normalizeCode(rawCode))
                .orElseThrow(() -> new InvalidPromoCodeException("Промокод «" + rawCode + "» не знайдено"));
        validateBusinessRules(promo, subtotal, LocalDateTime.now());
        return promo;
    }

    public void validateBusinessRules(PromoCode promo, BigDecimal subtotal, LocalDateTime now) {
        if (!promo.isActive()) {
            throw new InvalidPromoCodeException("Промокод «" + promo.getCode() + "» деактивовано");
        }
        if (promo.isExpired(now)) {
            throw new InvalidPromoCodeException("Термін дії промокоду «" + promo.getCode() + "» минув");
        }
        if (promo.isExhausted()) {
            throw new InvalidPromoCodeException("Ліміт використань промокоду «" + promo.getCode() + "» вичерпано");
        }
        if (subtotal.compareTo(promo.getMinOrderAmount()) < 0) {
            throw new InvalidPromoCodeException(
                    "Мінімальна сума для промокоду «" + promo.getCode() + "» становить " + promo.getMinOrderAmount() + " ₴"
            );
        }
    }

    @Transactional(readOnly = true)
    public List<PromoCodeDto> getAllPromoCodes() {
        return promoCodeRepository.findAllByOrderByIdDesc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public PromoCodeDto createPromoCode(PromoCodeFormDto form) {
        String code = normalizeCode(form.getCode());
        if (promoCodeRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new InvalidPromoCodeException("Промокод «" + code + "» вже існує");
        }
        if (form.getDiscountType() == DiscountType.PERCENTAGE
                && form.getDiscountValue().compareTo(BigDecimal.valueOf(90)) > 0) {
            throw new InvalidPromoCodeException("Відсоткова знижка не може перевищувати 90%");
        }

        PromoCode saved = promoCodeRepository.save(PromoCode.builder()
                .code(code)
                .discountType(form.getDiscountType())
                .discountValue(form.getDiscountValue())
                .minOrderAmount(form.getMinOrderAmount())
                .maxUses(form.getMaxUses())
                .usedCount(0)
                .expiresAt(form.getExpiresAt())
                .active(form.isActive())
                .build());
        return toDto(saved);
    }

    @Transactional
    public void toggleActive(Long id) {
        PromoCode promo = promoCodeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Промокод #" + id + " не знайдено"));
        promo.setActive(!promo.isActive());
        promoCodeRepository.save(promo);
    }

    private String normalizeCode(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new InvalidPromoCodeException("Введіть код промокоду");
        }
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    private PromoCodeDto toDto(PromoCode pc) {
        return new PromoCodeDto(
                pc.getId(),
                pc.getCode(),
                pc.getDiscountType(),
                pc.getDiscountValue(),
                pc.getMinOrderAmount(),
                pc.getMaxUses(),
                pc.getUsedCount(),
                pc.getExpiresAt(),
                pc.isActive()
        );
    }
}
