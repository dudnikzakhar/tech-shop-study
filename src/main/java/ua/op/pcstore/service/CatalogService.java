package ua.op.pcstore.service;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.op.pcstore.domain.Category;
import ua.op.pcstore.domain.Manufacturer;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.dto.*;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.CategoryRepository;
import ua.op.pcstore.repository.ManufacturerRepository;
import ua.op.pcstore.repository.ProductRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    private static final int MAX_PAGE_SIZE = 24;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;

    public List<CategoryDto> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc().stream()
                .map(this::toCategoryDto)
                .toList();
    }

    public List<ManufacturerDto> getAllManufacturers() {
        return manufacturerRepository.findAllByOrderByNameAsc().stream()
                .map(this::toManufacturerDto)
                .toList();
    }

    public List<ProductCardDto> getFeaturedProducts() {
        return productRepository.findTop4ByActiveTrueAndFeaturedTrueOrderByIdAsc().stream()
                .map(this::toCardDto)
                .toList();
    }

    public Page<ProductCardDto> searchCatalog(ProductFilterDto filter) {
        int safePage = Math.max(0, filter.getPage());
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, filter.getSize()));
        Pageable pageable = PageRequest.of(safePage, safeSize, resolveSort(filter.getSort()));

        Specification<Product> spec = (root, query, cb) -> {
            if (query != null && !Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                root.fetch("category", JoinType.INNER);
                root.fetch("manufacturer", JoinType.INNER);
            }

            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isTrue(root.get("active")));

            if (filter.getQ() != null && !filter.getQ().isBlank()) {
                String pattern = "%" + filter.getQ().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("model")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            if (filter.getCategory() != null && !filter.getCategory().isBlank()) {
                predicates.add(cb.equal(root.get("category").get("slug"), filter.getCategory().trim()));
            }
            if (filter.getManufacturerId() != null) {
                predicates.add(cb.equal(root.get("manufacturer").get("id"), filter.getManufacturerId()));
            }
            if (filter.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), filter.getMinPrice()));
            }
            if (filter.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), filter.getMaxPrice()));
            }
            if (filter.isInStockOnly()) {
                predicates.add(cb.greaterThan(root.get("stockQuantity"), 0));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return productRepository.findAll(spec, pageable).map(this::toCardDto);
    }

    public ProductDetailDto getActiveProductDetail(Long id) {
        Product product = productRepository.findDetailedById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Товар #" + id + " не знайдено або його знято з продажу"));
        return toDetailDto(product);
    }

    public Sort resolveSort(String sortParam) {
        if (sortParam == null) {
            return Sort.by(Sort.Order.desc("featured"), Sort.Order.asc("id"));
        }
        return switch (sortParam) {
            case "price_asc" -> Sort.by(Sort.Order.asc("price"), Sort.Order.asc("id"));
            case "price_desc" -> Sort.by(Sort.Order.desc("price"), Sort.Order.asc("id"));
            case "name_asc" -> Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"));
            case "stock_desc" -> Sort.by(Sort.Order.desc("stockQuantity"), Sort.Order.asc("id"));
            default -> Sort.by(Sort.Order.desc("featured"), Sort.Order.asc("id"));
        };
    }

    public ProductCardDto toCardDto(Product p) {
        return new ProductCardDto(
                p.getId(),
                p.getName(),
                p.getModel(),
                p.getCategory().getName(),
                p.getCategory().getSlug(),
                p.getManufacturer().getName(),
                p.getImageUrl(),
                p.getPrice(),
                p.getOldPrice(),
                p.getStockQuantity(),
                p.isActive(),
                p.isFeatured()
        );
    }

    public ProductDetailDto toDetailDto(Product p) {
        return new ProductDetailDto(
                p.getId(),
                p.getName(),
                p.getModel(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getCategory().getSlug(),
                p.getManufacturer().getId(),
                p.getManufacturer().getName(),
                p.getDescription(),
                p.getImageUrl(),
                new LinkedHashMap<>(p.getSpecifications()),
                p.getPrice(),
                p.getOldPrice(),
                p.getStockQuantity(),
                p.isActive(),
                p.isFeatured(),
                p.getVersion()
        );
    }

    private CategoryDto toCategoryDto(Category c) {
        return new CategoryDto(c.getId(), c.getName(), c.getSlug(), c.getDescription());
    }

    private ManufacturerDto toManufacturerDto(Manufacturer m) {
        return new ManufacturerDto(m.getId(), m.getName());
    }
}
