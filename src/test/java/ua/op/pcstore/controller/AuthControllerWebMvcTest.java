package ua.op.pcstore.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ua.op.pcstore.config.SecurityConfig;
import ua.op.pcstore.domain.Role;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.exception.DuplicateEmailException;
import ua.op.pcstore.service.CartService;
import ua.op.pcstore.service.UserService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private CartService cartService;

    @BeforeEach
    void setUp() {
        when(cartService.getOrCreateState(any())).thenReturn(new CartService.SessionCartState());
    }

    @Test
    void loginAndRegisterPagesRenderOk() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("registerForm"));
    }

    @Test
    void registerRedirectsToLoginWhenValid() throws Exception {
        when(userService.registerClient(any())).thenReturn(User.builder()
                .id(1L)
                .name("Тест")
                .email("test@pcstore.local")
                .role(Role.CLIENT)
                .build());

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Тест Користувач")
                        .param("email", "test@pcstore.local")
                        .param("password", "StrongPassphrase15!")
                        .param("confirmPassword", "StrongPassphrase15!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attributeExists("successMessage"));
    }

    @Test
    void registerReturnsFormOnPasswordMismatchValidationAndDuplicateEmail() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Тест")
                        .param("email", "test@pcstore.local")
                        .param("password", "StrongPassphrase15!")
                        .param("confirmPassword", "DifferentPassphrase15!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "confirmPassword"));

        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Т")
                        .param("email", "bad-email")
                        .param("password", "short")
                        .param("confirmPassword", "short"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "name", "email", "password"));

        when(userService.registerClient(any())).thenThrow(new DuplicateEmailException("olena@pcstore.local"));
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("name", "Олена")
                        .param("email", "olena@pcstore.local")
                        .param("password", "StrongPassphrase15!")
                        .param("confirmPassword", "StrongPassphrase15!"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "email"));
    }
}
