package ua.op.pcstore.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ua.op.pcstore.config.CustomUserDetails;
import ua.op.pcstore.config.SecurityConfig;
import ua.op.pcstore.domain.DiscountType;
import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.Role;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.dto.ProductFormDto;
import ua.op.pcstore.exception.DuplicateManufacturerException;
import ua.op.pcstore.exception.InvalidOrderStatusException;
import ua.op.pcstore.exception.InvalidPromoCodeException;
import ua.op.pcstore.service.*;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminProductController.class)
@Import(SecurityConfig.class)
class AdminProductControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminProductService adminProductService;
    @MockitoBean
    private CatalogService catalogService;
    @MockitoBean
    private OrderService orderService;
    @MockitoBean
    private PromoCodeService promoCodeService;
    @MockitoBean
    private CartService cartService;

    private CustomUserDetails adminPrincipal;
    private CustomUserDetails clientPrincipal;

    @BeforeEach
    void setUp() {
        when(cartService.getOrCreateState(any())).thenReturn(new CartService.SessionCartState());
        when(catalogService.getAllCategories()).thenReturn(List.of());
        when(catalogService.getAllManufacturers()).thenReturn(List.of());

        adminPrincipal = new CustomUserDetails(User.builder()
                .id(1L).name("Admin").email("admin@pcstore.local").passwordHash("h").role(Role.ADMIN).build());
        clientPrincipal = new CustomUserDetails(User.builder()
                .id(2L).name("Client").email("client@pcstore.local").passwordHash("h").role(Role.CLIENT).build());
    }

    @Test
    void enforcesAdminAccessControl() throws Exception {
        mockMvc.perform(get("/admin/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        mockMvc.perform(get("/admin/products").with(user(clientPrincipal)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/orders").with(user(clientPrincipal)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/promocodes").with(user(clientPrincipal)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminProductPagesAndMutationsWork() throws Exception {
        when(adminProductService.getAllProductsForAdmin()).thenReturn(List.of());
        when(adminProductService.getProductForm(10L)).thenReturn(new ProductFormDto());

        mockMvc.perform(get("/admin").with(user(adminPrincipal)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"));

        mockMvc.perform(get("/admin/products").with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/products"));

        mockMvc.perform(get("/admin/products/new").with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"));

        mockMvc.perform(post("/admin/products")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"));

        mockMvc.perform(post("/admin/products")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "RTX 5070 Ti")
                        .param("model", "GV-N507T")
                        .param("categoryId", "2")
                        .param("manufacturerId", "4")
                        .param("price", "78999.00")
                        .param("stockQuantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"));

        mockMvc.perform(get("/admin/products/10/edit").with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"));

        mockMvc.perform(post("/admin/products/10")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"));

        mockMvc.perform(post("/admin/products/10")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "RTX 5070 Ti")
                        .param("model", "GV-N507T")
                        .param("categoryId", "2")
                        .param("manufacturerId", "4")
                        .param("price", "78999.00")
                        .param("stockQuantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"));

        when(adminProductService.updateProduct(eq(10L), any()))
                .thenThrow(new OptimisticLockingFailureException("Conflict"));
        mockMvc.perform(post("/admin/products/10")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "RTX 5070 Ti")
                        .param("model", "GV-N507T")
                        .param("categoryId", "2")
                        .param("manufacturerId", "4")
                        .param("price", "78999.00")
                        .param("stockQuantity", "1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"))
                .andExpect(model().attributeExists("errorMessage"));

        mockMvc.perform(post("/admin/products/10/toggle-active")
                        .with(user(adminPrincipal))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"));

        mockMvc.perform(post("/admin/products")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "DDR5 Kit")
                        .param("model", "CMK32GX5")
                        .param("categoryId", "5")
                        .param("price", "5000.00")
                        .param("stockQuantity", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"))
                .andExpect(model().attributeHasFieldErrors("productForm", "manufacturerId"));

        when(adminProductService.createProduct(any()))
                .thenThrow(new DuplicateManufacturerException("ASUS"));
        mockMvc.perform(post("/admin/products")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "DDR5 Kit")
                        .param("model", "CMK32GX5")
                        .param("categoryId", "5")
                        .param("newManufacturerName", "asus")
                        .param("price", "5000.00")
                        .param("stockQuantity", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"))
                .andExpect(model().attributeHasFieldErrors("productForm", "newManufacturerName"));

        when(adminProductService.updateProduct(eq(10L), any()))
                .thenThrow(new DuplicateManufacturerException("Kingston"));
        mockMvc.perform(post("/admin/products/10")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("name", "DDR5 Kit")
                        .param("model", "CMK32GX5")
                        .param("categoryId", "5")
                        .param("newManufacturerName", "kingston")
                        .param("price", "5000.00")
                        .param("stockQuantity", "2"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"))
                .andExpect(model().attributeHasFieldErrors("productForm", "newManufacturerName"));
    }

    @Test
    void adminOrdersAndPromoCodesWork() throws Exception {
        when(orderService.getAllOrdersForAdmin(any(), eq(0), eq(15))).thenReturn(new PageImpl<>(List.of()));
        when(promoCodeService.getAllPromoCodes()).thenReturn(List.of());

        mockMvc.perform(get("/admin/orders").with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/orders"));

        mockMvc.perform(post("/admin/orders/5/status")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("status", "CONFIRMED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"))
                .andExpect(flash().attributeExists("successMessage"));

        when(orderService.updateStatusByAdmin(5L, OrderStatus.COMPLETED))
                .thenThrow(new InvalidOrderStatusException("Invalid"));
        mockMvc.perform(post("/admin/orders/5/status")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("status", "COMPLETED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"))
                .andExpect(flash().attributeExists("errorMessage"));

        mockMvc.perform(get("/admin/promocodes").with(user(adminPrincipal)))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/promocodes"));

        mockMvc.perform(post("/admin/promocodes")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("code", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/promocodes"));

        mockMvc.perform(post("/admin/promocodes")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("code", "NEW2026")
                        .param("discountType", DiscountType.FIXED.name())
                        .param("discountValue", "500.00")
                        .param("minOrderAmount", "2000.00")
                        .param("maxUses", "25"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/promocodes"));

        doThrow(new InvalidPromoCodeException("Duplicate"))
                .when(promoCodeService).createPromoCode(any());
        mockMvc.perform(post("/admin/promocodes")
                        .with(user(adminPrincipal))
                        .with(csrf())
                        .param("code", "NEW2026")
                        .param("discountType", DiscountType.FIXED.name())
                        .param("discountValue", new BigDecimal("500.00").toString())
                        .param("minOrderAmount", "2000.00")
                        .param("maxUses", "25"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/promocodes"))
                .andExpect(model().attributeExists("errorMessage"));

        mockMvc.perform(post("/admin/promocodes/3/toggle")
                        .with(user(adminPrincipal))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/promocodes"));
    }
}
