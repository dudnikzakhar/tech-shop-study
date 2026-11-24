package ua.op.pcstore.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import ua.op.pcstore.dto.ProductCardDto;
import ua.op.pcstore.dto.ProductFilterDto;
import ua.op.pcstore.service.CatalogService;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CatalogController {

    private final CatalogService catalogService;

    @GetMapping("/")
    public String home(@RequestParam(required = false) String category, Model model) {
        List<ProductCardDto> featured = catalogService.getFeaturedProducts();
        ProductFilterDto filter = new ProductFilterDto();
        filter.setCategory(category);
        filter.setSize(8);
        Page<ProductCardDto> popularPage = catalogService.searchCatalog(filter);

        model.addAttribute("categories", catalogService.getAllCategories());
        model.addAttribute("selectedCategory", category);
        model.addAttribute("featuredProducts", featured);
        model.addAttribute("heroProduct", featured.isEmpty() ? null : featured.get(0));
        model.addAttribute("popularProducts", popularPage.getContent());
        return "index";
    }

    @GetMapping("/catalog")
    public String catalog(@ModelAttribute("filter") ProductFilterDto filter, Model model) {
        Page<ProductCardDto> productsPage = catalogService.searchCatalog(filter);
        model.addAttribute("productsPage", productsPage);
        model.addAttribute("categories", catalogService.getAllCategories());
        model.addAttribute("manufacturers", catalogService.getAllManufacturers());
        return "catalog";
    }

    @GetMapping("/products/{id}")
    public String productDetail(@PathVariable Long id, Model model) {
        model.addAttribute("product", catalogService.getActiveProductDetail(id));
        return "product";
    }
}
