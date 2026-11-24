package ua.op.pcstore.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ua.op.pcstore.domain.Role;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.dto.RegisterRequestDto;
import ua.op.pcstore.exception.DuplicateEmailException;
import ua.op.pcstore.exception.ResourceNotFoundException;
import ua.op.pcstore.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceUnitTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registerClientNormalizesEmailEncodesPasswordAndSetsClientRole() {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setName("  Іван Петренко  ");
        dto.setEmail("  Ivan.Petrenko@Example.COM ");
        dto.setPassword("VeryStrongPassphrase15");
        dto.setConfirmPassword("VeryStrongPassphrase15");

        when(userRepository.existsByEmailIgnoreCase("ivan.petrenko@example.com")).thenReturn(false);
        when(passwordEncoder.encode("VeryStrongPassphrase15")).thenReturn("$argon2id$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(42L);
            return u;
        });

        User saved = userService.registerClient(dto);

        assertThat(saved.getId()).isEqualTo(42L);
        assertThat(saved.getName()).isEqualTo("Іван Петренко");
        assertThat(saved.getEmail()).isEqualTo("ivan.petrenko@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("$argon2id$hashed");
        assertThat(saved.getRole()).isEqualTo(Role.CLIENT);
    }

    @Test
    void registerClientThrowsOnDuplicateEmail() {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setName("Олена");
        dto.setEmail("Olena@pcstore.local");
        dto.setPassword("VeryStrongPassphrase15");
        dto.setConfirmPassword("VeryStrongPassphrase15");

        when(userRepository.existsByEmailIgnoreCase("olena@pcstore.local")).thenReturn(true);

        assertThatThrownBy(() -> userService.registerClient(dto))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("olena@pcstore.local");
        verify(userRepository, never()).save(any());
    }

    @Test
    void getByIdReturnsUserOrThrowsNotFound() {
        User user = User.builder().id(1L).name("Test").email("test@pcstore.local").role(Role.CLIENT).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(userService.getById(1L)).isSameAs(user);
        assertThatThrownBy(() -> userService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
