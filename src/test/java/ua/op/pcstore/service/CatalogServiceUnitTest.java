package ua.op.pcstore.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import ua.op.pcstore.domain.Category;
import ua.op.pcstore.domain.Manufacturer;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.dto.ProductDetailDto;
import ua.op.pcstore.dto.ProductFilterDto;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.CategoryRepository;
import ua.op.pcstore.repository.ManufacturerRepository;
import ua.op.pcstore.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceUnitTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ManufacturerRepository manufacturerRepository;

    @InjectMocks
    private CatalogService catalogService;

    @Test
    void resolveSortSupportsAllWhitelistedKeysAndFallback() {
        assertThat(catalogService.resolveSort(null).getOrderFor("featured").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(catalogService.resolveSort("price_asc").getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(catalogService.resolveSort("price_desc").getOrderFor("price").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(catalogService.resolveSort("name_asc").getOrderFor("name").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(catalogService.resolveSort("stock_desc").getOrderFor("stockQuantity").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(catalogService.resolveSort("unknown").getOrderFor("featured")).isNotNull();
    }

    @Test
    void categoriesManufacturersFeaturedAndDetailMapCorrectly() {
        Category cat = Category.builder().id(1L).name("Процесори").slug("cpu").description("Desc").build();
        Manufacturer mfg = Manufacturer.builder().id(2L).name("AMD").build();
        Product active = Product.builder()
                .id(10L)
                .name("Ryzen 7")
                .model("100-1")
                .category(cat)
                .manufacturer(mfg)
                .price(new BigDecimal("14499.00"))
                .stockQuantity(4)
                .active(true)
                .featured(true)
                .specifications(Map.of("Сокет", "AM5"))
                .version(1L)
                .build();
        Product archived = Product.builder()
                .id(11L)
                .name("Old")
                .model("OLD")
                .category(cat)
                .manufacturer(mfg)
                .price(BigDecimal.TEN)
                .stockQuantity(0)
                .active(false)
                .build();

        when(categoryRepository.findAllByOrderByNameAsc()).thenReturn(List.of(cat));
        when(manufacturerRepository.findAllByOrderByNameAsc()).thenReturn(List.of(mfg));
        when(productRepository.findTop4ByActiveTrueAndFeaturedTrueOrderByIdAsc()).thenReturn(List.of(active));
        when(productRepository.findDetailedById(10L)).thenReturn(Optional.of(active));
        when(productRepository.findDetailedById(11L)).thenReturn(Optional.of(archived));
        when(productRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(active)));

        assertThat(catalogService.getAllCategories()).hasSize(1);
        assertThat(catalogService.getAllManufacturers()).hasSize(1);
        assertThat(catalogService.getFeaturedProducts()).hasSize(1);

        ProductDetailDto detail = catalogService.getActiveProductDetail(10L);
        assertThat(detail.specifications()).containsEntry("Сокет", "AM5");

        assertThatThrownBy(() -> catalogService.getActiveProductDetail(11L))
                .isInstanceOf(ResourceNotFoundException.class);

        ProductFilterDto filter = new ProductFilterDto();
        filter.setPage(-1);
        filter.setSize(100);
        assertThat(catalogService.searchCatalog(filter).getContent()).hasSize(1);
    }
}
