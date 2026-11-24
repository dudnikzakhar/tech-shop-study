package ua.op.pcstore.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PromoCodeUnitTest {

    @Mock
    private PromoCodeRepository promoCodeRepository;

    @InjectMocks
    private PromoCodeService promoCodeService;

    @Test
    void percentageDiscountCalculatesWithHalfUpRounding() {
        PromoCode promo = PromoCode.builder()
                .code("TECH10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(new BigDecimal("1000.00"))
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .build();

        BigDecimal discount = promo.calculateDiscount(new BigDecimal("1999.95"));
        assertThat(discount).isEqualByComparingTo("200.00");
        assertThat(promo.calculateDiscount(null)).isEqualByComparingTo("0.00");
        assertThat(promo.calculateDiscount(BigDecimal.ZERO)).isEqualByComparingTo("0.00");
    }

    @Test
    void fixedDiscountNeverExceedsSubtotal() {
        PromoCode promo = PromoCode.builder()
                .code("SAVE500")
                .discountType(DiscountType.FIXED)
                .discountValue(new BigDecimal("500.00"))
                .minOrderAmount(BigDecimal.ZERO)
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .build();

        BigDecimal discount = promo.calculateDiscount(new BigDecimal("350.00"));
        assertThat(discount).isEqualByComparingTo("350.00");
    }

    @Test
    void expiredPromoCodeIsRejected() {
        PromoCode expired = PromoCode.builder()
                .code("EXPIRED20")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("20.00"))
                .minOrderAmount(BigDecimal.ZERO)
                .maxUses(10)
                .usedCount(0)
                .expiresAt(LocalDateTime.now().minusDays(1))
                .active(true)
                .build();

        assertThatThrownBy(() -> promoCodeService.validateBusinessRules(expired, new BigDecimal("5000.00"), LocalDateTime.now()))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("Термін дії");
    }

    @Test
    void exhaustedPromoCodeIsRejected() {
        PromoCode exhausted = PromoCode.builder()
                .code("LIMITED1")
                .discountType(DiscountType.FIXED)
                .discountValue(new BigDecimal("300.00"))
                .minOrderAmount(BigDecimal.ZERO)
                .maxUses(1)
                .usedCount(1)
                .active(true)
                .build();

        assertThatThrownBy(() -> promoCodeService.validateBusinessRules(exhausted, new BigDecimal("5000.00"), LocalDateTime.now()))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("Ліміт використань");
        assertThatThrownBy(exhausted::incrementUsage)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void inactivePromoCodeIsRejected() {
        PromoCode inactive = PromoCode.builder()
                .code("OFF10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(BigDecimal.ZERO)
                .maxUses(10)
                .usedCount(0)
                .active(false)
                .build();

        assertThatThrownBy(() -> promoCodeService.validateBusinessRules(inactive, new BigDecimal("5000.00"), LocalDateTime.now()))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("деактивовано");
    }

    @Test
    void subtotalBelowMinimumAmountIsRejected() {
        PromoCode promo = PromoCode.builder()
                .code("SAVE500")
                .discountType(DiscountType.FIXED)
                .discountValue(new BigDecimal("500.00"))
                .minOrderAmount(new BigDecimal("5000.00"))
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .build();

        assertThatThrownBy(() -> promoCodeService.validateBusinessRules(promo, new BigDecimal("4999.99"), LocalDateTime.now()))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("Мінімальна сума");
    }

    @Test
    void validateForPreviewNormalizesAndHandlesBlankOrMissing() {
        PromoCode promo = PromoCode.builder()
                .id(1L)
                .code("TECH10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(new BigDecimal("2000.00"))
                .maxUses(100)
                .usedCount(0)
                .expiresAt(LocalDateTime.now().plusDays(10))
                .active(true)
                .build();

        when(promoCodeRepository.findByCodeIgnoreCase("TECH10")).thenReturn(Optional.of(promo));

        PromoCode validated = promoCodeService.validateForPreview("  tech10 ", new BigDecimal("3000.00"));
        assertThat(validated.getCode()).isEqualTo("TECH10");

        assertThatThrownBy(() -> promoCodeService.validateForPreview("   ", new BigDecimal("3000.00")))
                .isInstanceOf(InvalidPromoCodeException.class);

        when(promoCodeRepository.findByCodeIgnoreCase("NONE")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> promoCodeService.validateForPreview("none", new BigDecimal("3000.00")))
                .isInstanceOf(InvalidPromoCodeException.class);
    }

    @Test
    void getAllPromoCodesMapsEntitiesToDtos() {
        PromoCode promo = PromoCode.builder()
                .id(1L)
                .code("TECH10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(new BigDecimal("2000.00"))
                .maxUses(100)
                .usedCount(2)
                .active(true)
                .build();
        when(promoCodeRepository.findAllByOrderByIdDesc()).thenReturn(List.of(promo));

        List<PromoCodeDto> list = promoCodeService.getAllPromoCodes();

        assertThat(list).hasSize(1);
        assertThat(list.get(0).code()).isEqualTo("TECH10");
        assertThat(list.get(0).usedCount()).isEqualTo(2);
    }

    @Test
    void createPromoCodePersistsValidAndRejectsDuplicateOrExcessPercentage() {
        PromoCodeFormDto form = new PromoCodeFormDto();
        form.setCode(" spring25 ");
        form.setDiscountType(DiscountType.PERCENTAGE);
        form.setDiscountValue(new BigDecimal("25.00"));
        form.setMinOrderAmount(new BigDecimal("1500.00"));
        form.setMaxUses(30);
        form.setActive(true);

        when(promoCodeRepository.findByCodeIgnoreCase("SPRING25")).thenReturn(Optional.empty());
        when(promoCodeRepository.save(any(PromoCode.class))).thenAnswer(inv -> {
            PromoCode pc = inv.getArgument(0);
            pc.setId(7L);
            return pc;
        });

        PromoCodeDto created = promoCodeService.createPromoCode(form);
        assertThat(created.id()).isEqualTo(7L);
        assertThat(created.code()).isEqualTo("SPRING25");

        when(promoCodeRepository.findByCodeIgnoreCase("SPRING25")).thenReturn(Optional.of(new PromoCode()));
        assertThatThrownBy(() -> promoCodeService.createPromoCode(form))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("вже існує");

        PromoCodeFormDto overLimit = new PromoCodeFormDto();
        overLimit.setCode("MEGA95");
        overLimit.setDiscountType(DiscountType.PERCENTAGE);
        overLimit.setDiscountValue(new BigDecimal("95.00"));
        overLimit.setMinOrderAmount(BigDecimal.ZERO);
        overLimit.setMaxUses(10);
        when(promoCodeRepository.findByCodeIgnoreCase("MEGA95")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> promoCodeService.createPromoCode(overLimit))
                .isInstanceOf(InvalidPromoCodeException.class)
                .hasMessageContaining("90%");
    }

    @Test
    void toggleActiveUpdatesFlagAndThrowsWhenMissing() {
        PromoCode promo = PromoCode.builder().id(5L).code("TECH10").active(true).build();
        when(promoCodeRepository.findById(5L)).thenReturn(Optional.of(promo));
        when(promoCodeRepository.save(any(PromoCode.class))).thenAnswer(inv -> inv.getArgument(0));

        promoCodeService.toggleActive(5L);
        assertThat(promo.isActive()).isFalse();

        when(promoCodeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> promoCodeService.toggleActive(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
