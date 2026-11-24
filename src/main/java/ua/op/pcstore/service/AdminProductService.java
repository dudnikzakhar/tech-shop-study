package ua.op.pcstore.service;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final CatalogService catalogService;

    @Transactional(readOnly = true)
    public List<ProductCardDto> getAllProductsForAdmin() {
        return productRepository.findAllByOrderByActiveDescIdDesc().stream()
                .map(catalogService::toCardDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductFormDto getProductForm(Long id) {
        Product p = productRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + id + " не знайдено"));

        ProductFormDto form = new ProductFormDto();
        form.setId(p.getId());
        form.setName(p.getName());
        form.setModel(p.getModel());
        form.setCategoryId(p.getCategory().getId());
        form.setManufacturerId(p.getManufacturer().getId());
        form.setDescription(p.getDescription());
        form.setImageUrl(p.getImageUrl());
        form.setPrice(p.getPrice());
        form.setOldPrice(p.getOldPrice());
        form.setStockQuantity(p.getStockQuantity());
        form.setActive(p.isActive());
        form.setFeatured(p.isFeatured());
        form.setVersion(p.getVersion());
        form.setSpecificationsText(formatSpecifications(p.getSpecifications()));
        return form;
    }

    @Transactional
    public Product createProduct(ProductFormDto form) {
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Категорію не знайдено"));
        Manufacturer manufacturer = resolveManufacturer(form);

        Product product = Product.builder()
                .name(form.getName().trim())
                .model(form.getModel().trim())
                .category(category)
                .manufacturer(manufacturer)
                .description(form.getDescription() == null ? null : form.getDescription().trim())
                .imageUrl(normalizeImageUrl(form.getImageUrl()))
                .price(form.getPrice())
                .oldPrice(form.getOldPrice())
                .stockQuantity(form.getStockQuantity())
                .active(form.isActive())
                .featured(form.isFeatured())
                .specifications(parseSpecifications(form.getSpecificationsText()))
                .build();

        return productRepository.save(product);
    }

    @Transactional
    public Product updateProduct(Long id, ProductFormDto form) {
        Product product = productRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + id + " не знайдено"));

        if (form.getVersion() != null && !Objects.equals(product.getVersion(), form.getVersion())) {
            throw new OptimisticLockingFailureException("Версія товару застаріла");
        }

        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Категорію не знайдено"));
        Manufacturer manufacturer = resolveManufacturer(form);

        product.setName(form.getName().trim());
        product.setModel(form.getModel().trim());
        product.setCategory(category);
        product.setManufacturer(manufacturer);
        product.setDescription(form.getDescription() == null ? null : form.getDescription().trim());
        product.setImageUrl(normalizeImageUrl(form.getImageUrl()));
        product.setPrice(form.getPrice());
        product.setOldPrice(form.getOldPrice());
        product.setStockQuantity(form.getStockQuantity());
        product.setActive(form.isActive());
        product.setFeatured(form.isFeatured());

        product.getSpecifications().clear();
        product.getSpecifications().putAll(parseSpecifications(form.getSpecificationsText()));

        return productRepository.save(product);
    }

    @Transactional
    public void toggleActive(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + id + " не знайдено"));
        product.setActive(!product.isActive());
        productRepository.save(product);
    }

    private Manufacturer resolveManufacturer(ProductFormDto form) {
        String rawNew = form.getNewManufacturerName();
        if (rawNew != null && !rawNew.isBlank()) {
            String normalized = rawNew.trim().replaceAll("\\s+", " ");
            Optional<Manufacturer> existing = manufacturerRepository.findByNameIgnoreCase(normalized);
            if (existing.isPresent()) {
                throw new DuplicateManufacturerException(existing.get().getName());
            }
            return manufacturerRepository.save(Manufacturer.builder().name(normalized).build());
        }
        if (form.getManufacturerId() != null) {
            return manufacturerRepository.findById(form.getManufacturerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Виробника не знайдено"));
        }
        throw new ResourceNotFoundException("Виробника не обрано");
    }

    private String normalizeImageUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return "/images/cpu.svg";
        }
        String trimmed = raw.trim();
        if (!trimmed.startsWith("/images/")) {
            return "/images/cpu.svg";
        }
        return trimmed;
    }

    private Map<String, String> parseSpecifications(String text) {
        Map<String, String> map = new LinkedHashMap<>();
        if (text == null || text.isBlank()) {
            return map;
        }
        for (String line : text.split("\\r?\\n")) {
            int sep = line.indexOf(':');
            if (sep > 0 && sep < line.length() - 1) {
                String key = line.substring(0, sep).trim();
                String val = line.substring(sep + 1).trim();
                if (!key.isEmpty() && !val.isEmpty()) {
                    map.put(key, val);
                }
            }
        }
        return map;
    }

    private String formatSpecifications(Map<String, String> specs) {
        if (specs == null || specs.isEmpty()) {
            return "";
        }
        return specs.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining("\n"));
    }
}
