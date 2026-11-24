package ua.op.pcstore.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ua.op.pcstore.dto.RegisterRequestDto;
import ua.op.pcstore.exception.DuplicateEmailException;
import ua.op.pcstore.service.UserService;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerForm", new RegisterRequestDto());
        return "register";
    }

    @PostMapping("/register")
    public String registerSubmit(
            @Valid @ModelAttribute("registerForm") RegisterRequestDto form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes
    ) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Паролі не співпадають");
        }
        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            userService.registerClient(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Обліковий запис створено! Увійдіть за своїм email та паролем.");
            return "redirect:/login";
        } catch (DuplicateEmailException ex) {
            bindingResult.rejectValue("email", "email.duplicate", ex.getMessage());
            return "register";
        }
    }
}
