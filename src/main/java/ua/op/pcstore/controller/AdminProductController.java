package ua.op.pcstore.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.dto.ProductFormDto;
import ua.op.pcstore.dto.PromoCodeFormDto;
import ua.op.pcstore.exception.DomainException;
import ua.op.pcstore.exception.DuplicateManufacturerException;
import ua.op.pcstore.service.AdminProductService;
import ua.op.pcstore.service.CatalogService;
import ua.op.pcstore.service.OrderService;
import ua.op.pcstore.service.PromoCodeService;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminProductController {

    private static final List<String> AVAILABLE_IMAGES = List.of(
            "/images/cpu.svg",
            "/images/gpu.svg",
            "/images/laptop.svg",
            "/images/ssd.svg",
            "/images/ram.svg",
            "/images/peripherals.svg",
            "/images/products/amd-ryzen-7-7800x3d.jpg",
            "/images/products/amd-ryzen-7-9800x3d.jpg",
            "/images/products/intel-core-ultra-7-265k.jpg",
            "/images/products/asus-dual-rtx-5060.jpg",
            "/images/products/gigabyte-rtx-5070-ti.jpg",
            "/images/products/gigabyte-rx-9070.jpg",
            "/images/products/asus-tuf-rx-9070-xt.jpg",
            "/images/products/acer-nitro-v-16s.jpg",
            "/images/products/asus-tuf-gaming-a15.jpg",
            "/images/products/kingston-fury-beast-ddr5.jpg",
            "/images/products/patriot-viper-venom-ddr5.jpg",
            "/images/products/aula-f75-black.jpg",
            "/images/products/gravastar-mercury-k1-pro.jpg",
            "/images/products/logitech-g-pro-x3.jpg"
    );

    private final AdminProductService adminProductService;
    private final CatalogService catalogService;
    private final OrderService orderService;
    private final PromoCodeService promoCodeService;

    @GetMapping
    public String adminIndex() {
        return "redirect:/admin/products";
    }

    @GetMapping("/products")
    public String productsList(Model model) {
        model.addAttribute("products", adminProductService.getAllProductsForAdmin());
        return "admin/products";
    }

    @GetMapping("/products/new")
    public String newProductForm(Model model) {
        model.addAttribute("productForm", new ProductFormDto());
        populateProductFormReferences(model);
        return "admin/product-form";
    }

    @PostMapping("/products")
    public String createProduct(
            @Valid @ModelAttribute("productForm") ProductFormDto form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        validateManufacturerSelection(form, bindingResult);
        if (bindingResult.hasErrors()) {
            populateProductFormReferences(model);
            return "admin/product-form";
        }
        try {
            adminProductService.createProduct(form);
            redirectAttributes.addFlashAttribute("successMessage", "Товар успішно створено.");
            return "redirect:/admin/products";
        } catch (DuplicateManufacturerException ex) {
            bindingResult.rejectValue("newManufacturerName", "manufacturer.duplicate", ex.getMessage());
            populateProductFormReferences(model);
            return "admin/product-form";
        }
    }

    @GetMapping("/products/{id}/edit")
    public String editProductForm(@PathVariable Long id, Model model) {
        model.addAttribute("productForm", adminProductService.getProductForm(id));
        populateProductFormReferences(model);
        return "admin/product-form";
    }

    @PostMapping("/products/{id}")
    public String updateProduct(
            @PathVariable Long id,
            @Valid @ModelAttribute("productForm") ProductFormDto form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        form.setId(id);
        validateManufacturerSelection(form, bindingResult);
        if (bindingResult.hasErrors()) {
            populateProductFormReferences(model);
            return "admin/product-form";
        }
        try {
            adminProductService.updateProduct(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Товар оновлено.");
            return "redirect:/admin/products";
        } catch (DuplicateManufacturerException ex) {
            bindingResult.rejectValue("newManufacturerName", "manufacturer.duplicate", ex.getMessage());
            populateProductFormReferences(model);
            return "admin/product-form";
        } catch (OptimisticLockingFailureException ex) {
            model.addAttribute("errorMessage",
                    "Конфлікт версій: товар було змінено паралельно. Перезавантажте форму для отримання актуальних даних.");
            populateProductFormReferences(model);
            return "admin/product-form";
        }
    }

    @PostMapping("/products/{id}/toggle-active")
    public String toggleProductActive(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        adminProductService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Статус видимості товару змінено.");
        return "redirect:/admin/products";
    }

    @GetMapping("/orders")
    public String ordersList(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            Model model
    ) {
        model.addAttribute("ordersPage", orderService.getAllOrdersForAdmin(status, page, 15));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/orders";
    }

    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status,
            RedirectAttributes redirectAttributes
    ) {
        try {
            orderService.updateStatusByAdmin(id, status);
            redirectAttributes.addFlashAttribute("successMessage", "Статус замовлення оновлено на «" + status.getLabelUk() + "».");
        } catch (DomainException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/orders";
    }

    @GetMapping("/promocodes")
    public String promoCodesPage(Model model) {
        model.addAttribute("promoCodes", promoCodeService.getAllPromoCodes());
        model.addAttribute("promoForm", new PromoCodeFormDto());
        return "admin/promocodes";
    }

    @PostMapping("/promocodes")
    public String createPromoCode(
            @Valid @ModelAttribute("promoForm") PromoCodeFormDto form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("promoCodes", promoCodeService.getAllPromoCodes());
            return "admin/promocodes";
        }
        try {
            promoCodeService.createPromoCode(form);
            redirectAttributes.addFlashAttribute("successMessage", "Промокод створено.");
            return "redirect:/admin/promocodes";
        } catch (DomainException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("promoCodes", promoCodeService.getAllPromoCodes());
            return "admin/promocodes";
        }
    }

    @PostMapping("/promocodes/{id}/toggle")
    public String togglePromoCode(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        promoCodeService.toggleActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Статус промокоду змінено.");
        return "redirect:/admin/promocodes";
    }

    private void validateManufacturerSelection(ProductFormDto form, BindingResult bindingResult) {
        boolean hasExisting = form.getManufacturerId() != null;
        boolean hasNew = form.getNewManufacturerName() != null && !form.getNewManufacturerName().isBlank();
        if (!hasExisting && !hasNew) {
            bindingResult.rejectValue("manufacturerId", "manufacturer.required",
                    "Оберіть виробника зі списку або введіть нового");
        }
    }

    private void populateProductFormReferences(Model model) {
        model.addAttribute("categories", catalogService.getAllCategories());
        model.addAttribute("manufacturers", catalogService.getAllManufacturers());
        model.addAttribute("availableImages", AVAILABLE_IMAGES);
    }
}
