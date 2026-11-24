package ua.op.pcstore.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/error")
public class CustomErrorController {

    @GetMapping("/403")
    public String forbidden(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Доступ заборонено");
        model.addAttribute("errorMessage", "У вас недостатньо прав для перегляду цієї сторінки або виконання операції.");
        return "error/error";
    }
}
