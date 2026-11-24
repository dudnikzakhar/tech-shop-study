package ua.op.pcstore.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import ua.op.pcstore.domain.Category;
import ua.op.pcstore.domain.Manufacturer;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.dto.ProductCardDto;
import ua.op.pcstore.dto.ProductFormDto;
import ua.op.pcstore.exception.DuplicateManufacturerException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.CategoryRepository;
import ua.op.pcstore.repository.ManufacturerRepository;
import ua.op.pcstore.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminProductServiceUnitTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ManufacturerRepository manufacturerRepository;
    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private AdminProductService adminProductService;

    private Category category;
    private Manufacturer manufacturer;
    private Product product;

    @BeforeEach
    void setUp() {
        category = Category.builder().id(1L).name("Процесори").slug("cpu").build();
        manufacturer = Manufacturer.builder().id(2L).name("AMD").build();
        Map<String, String> specs = new LinkedHashMap<>();
        specs.put("Сокет", "AM5");
        specs.put("Ядра", "8");

        product = Product.builder()
                .id(10L)
                .name("AMD Ryzen 7 9800X3D")
                .model("100-000001084")
                .category(category)
                .manufacturer(manufacturer)
                .description("Опис")
                .imageUrl("/images/products/amd-ryzen-7-9800x3d.jpg")
                .price(new BigDecimal("20999.00"))
                .oldPrice(new BigDecimal("22499.00"))
                .stockQuantity(3)
                .active(true)
                .featured(true)
                .version(5L)
                .specifications(specs)
                .build();
    }

    @Test
    void getAllProductsForAdminMapsEntitiesToCards() {
        ProductCardDto card = new ProductCardDto(
                10L, "AMD Ryzen 7 9800X3D", "100-000001084", "Процесори", "cpu",
                "AMD", "/images/products/amd-ryzen-7-9800x3d.jpg",
                new BigDecimal("20999.00"), new BigDecimal("22499.00"), 3, true, true
        );
        when(productRepository.findAllByOrderByActiveDescIdDesc()).thenReturn(List.of(product));
        when(catalogService.toCardDto(product)).thenReturn(card);

        List<ProductCardDto> result = adminProductService.getAllProductsForAdmin();

        assertThat(result).containsExactly(card);
    }

    @Test
    void getProductFormPopulatesAllFieldsAndFormattedSpecs() {
        when(productRepository.findDetailedById(10L)).thenReturn(Optional.of(product));

        ProductFormDto form = adminProductService.getProductForm(10L);

        assertThat(form.getId()).isEqualTo(10L);
        assertThat(form.getName()).isEqualTo("AMD Ryzen 7 9800X3D");
        assertThat(form.getCategoryId()).isEqualTo(1L);
        assertThat(form.getManufacturerId()).isEqualTo(2L);
        assertThat(form.getVersion()).isEqualTo(5L);
        assertThat(form.getSpecificationsText()).isEqualTo("Сокет: AM5\nЯдра: 8");
    }

    @Test
    void getProductFormThrowsWhenProductMissing() {
        when(productRepository.findDetailedById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductService.getProductForm(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createProductNormalizesImageUrlAndParsesSpecifications() {
        ProductFormDto form = validForm();
        form.setImageUrl("  http://evil.example/img.png  ");
        form.setDescription(null);
        form.setSpecificationsText("Сокет: AM5\ninvalidline\n:emptykey\nemptyval:\nКеш: 96 МБ");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findById(2L)).thenReturn(Optional.of(manufacturer));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product saved = adminProductService.createProduct(form);

        assertThat(saved.getName()).isEqualTo("Intel Core Ultra 7 265K");
        assertThat(saved.getModel()).isEqualTo("BX80768265K");
        assertThat(saved.getDescription()).isNull();
        assertThat(saved.getImageUrl()).isEqualTo("/images/cpu.svg");
        assertThat(saved.getSpecifications()).containsExactly(
                Map.entry("Сокет", "AM5"),
                Map.entry("Кеш", "96 МБ")
        );
    }

    @Test
    void createProductUsesDefaultImageWhenBlankAndKeepsValidLocalImage() {
        ProductFormDto blankImgForm = validForm();
        blankImgForm.setImageUrl("   ");
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findById(2L)).thenReturn(Optional.of(manufacturer));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product withBlank = adminProductService.createProduct(blankImgForm);
        assertThat(withBlank.getImageUrl()).isEqualTo("/images/cpu.svg");

        ProductFormDto localImgForm = validForm();
        localImgForm.setImageUrl(" /images/products/intel-core-ultra-7-265k.jpg ");
        localImgForm.setSpecificationsText("   ");

        Product withLocal = adminProductService.createProduct(localImgForm);
        assertThat(withLocal.getImageUrl()).isEqualTo("/images/products/intel-core-ultra-7-265k.jpg");
        assertThat(withLocal.getSpecifications()).isEmpty();
    }

    @Test
    void createProductThrowsWhenCategoryOrManufacturerMissing() {
        ProductFormDto form = validForm();
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductService.createProduct(form))
                .isInstanceOf(ResourceNotFoundException.class);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminProductService.createProduct(form))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateProductUpdatesFieldsAndSpecifications() {
        ProductFormDto form = validForm();
        form.setVersion(5L);
        form.setImageUrl("/images/products/amd-ryzen-7-7800x3d.jpg");
        form.setSpecificationsText("Сокет: LGA1851\r\nЯдра: 20");

        when(productRepository.findDetailedById(10L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findById(2L)).thenReturn(Optional.of(manufacturer));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product updated = adminProductService.updateProduct(10L, form);

        assertThat(updated.getName()).isEqualTo("Intel Core Ultra 7 265K");
        assertThat(updated.getImageUrl()).isEqualTo("/images/products/amd-ryzen-7-7800x3d.jpg");
        assertThat(updated.getSpecifications()).containsExactly(
                Map.entry("Сокет", "LGA1851"),
                Map.entry("Ядра", "20")
        );
    }

    @Test
    void updateProductThrowsOnOptimisticLockVersionMismatch() {
        ProductFormDto form = validForm();
        form.setVersion(4L);
        when(productRepository.findDetailedById(10L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> adminProductService.updateProduct(10L, form))
                .isInstanceOf(OptimisticLockingFailureException.class);
        verify(productRepository, never()).save(any());
    }

    @Test
    void updateProductThrowsWhenReferencedEntitiesMissing() {
        ProductFormDto form = validForm();
        form.setVersion(null);

        when(productRepository.findDetailedById(10L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductService.updateProduct(10L, form))
                .isInstanceOf(ResourceNotFoundException.class);

        when(productRepository.findDetailedById(10L)).thenReturn(Optional.of(product));
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductService.updateProduct(10L, form))
                .isInstanceOf(ResourceNotFoundException.class);

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findById(2L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductService.updateProduct(10L, form))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void toggleActiveFlipsStatusAndThrowsWhenMissing() {
        when(productRepository.findById(10L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        adminProductService.toggleActive(10L);
        assertThat(product.isActive()).isFalse();

        when(productRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> adminProductService.toggleActive(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createProductCreatesNewManufacturerWhenNotDuplicate() {
        ProductFormDto form = validForm();
        form.setManufacturerId(null);
        form.setNewManufacturerName("  Corsair   Gaming ");

        Manufacturer createdMfg = Manufacturer.builder().id(20L).name("Corsair Gaming").build();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findByNameIgnoreCase("Corsair Gaming")).thenReturn(Optional.empty());
        when(manufacturerRepository.save(any(Manufacturer.class))).thenReturn(createdMfg);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product saved = adminProductService.createProduct(form);

        assertThat(saved.getManufacturer().getName()).isEqualTo("Corsair Gaming");
    }

    @Test
    void createProductRejectsDuplicateNewManufacturerAndMissingManufacturer() {
        ProductFormDto duplicateForm = validForm();
        duplicateForm.setManufacturerId(null);
        duplicateForm.setNewManufacturerName("  amd ");

        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(manufacturerRepository.findByNameIgnoreCase("amd")).thenReturn(Optional.of(manufacturer));

        assertThatThrownBy(() -> adminProductService.createProduct(duplicateForm))
                .isInstanceOf(DuplicateManufacturerException.class)
                .hasMessageContaining("AMD");
        verify(manufacturerRepository, never()).save(any());

        ProductFormDto emptyMfgForm = validForm();
        emptyMfgForm.setManufacturerId(null);
        emptyMfgForm.setNewManufacturerName("   ");

        assertThatThrownBy(() -> adminProductService.createProduct(emptyMfgForm))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private ProductFormDto validForm() {
        ProductFormDto dto = new ProductFormDto();
        dto.setName("  Intel Core Ultra 7 265K  ");
        dto.setModel("  BX80768265K  ");
        dto.setCategoryId(1L);
        dto.setManufacturerId(2L);
        dto.setDescription("  Опис процесора  ");
        dto.setImageUrl("/images/cpu.svg");
        dto.setPrice(new BigDecimal("17199.00"));
        dto.setOldPrice(new BigDecimal("18899.00"));
        dto.setStockQuantity(3);
        dto.setActive(true);
        dto.setFeatured(false);
        return dto;
    }
}
