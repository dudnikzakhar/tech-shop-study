package ua.op.pcstore.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequestDto {

    @NotBlank(message = "Вкажіть ім'я")
    @Size(min = 2, max = 100, message = "Ім'я має містити від 2 до 100 символів")
    private String name;

    @NotBlank(message = "Вкажіть електронну пошту")
    @Email(message = "Некоректний формат електронної пошти")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Вкажіть пароль")
    @Size(min = 15, max = 128, message = "Пароль має містити від 15 до 128 символів (NIST SP 800-63B-4)")
    private String password;

    @NotBlank(message = "Підтвердіть пароль")
    private String confirmPassword;
}
