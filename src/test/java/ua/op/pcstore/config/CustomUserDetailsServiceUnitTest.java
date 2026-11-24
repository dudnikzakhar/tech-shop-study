package ua.op.pcstore.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import ua.op.pcstore.domain.Role;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.repository.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceUnitTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void loadUserByUsernameReturnsUserDetailsOrThrows() {
        User user = User.builder()
                .id(1L)
                .name("Admin")
                .email("admin@pcstore.local")
                .passwordHash("$argon2id$hash")
                .role(Role.ADMIN)
                .build();
        when(userRepository.findByEmailIgnoreCase("admin@pcstore.local")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("missing@pcstore.local")).thenReturn(Optional.empty());

        CustomUserDetails details = (CustomUserDetails) service.loadUserByUsername("admin@pcstore.local");
        assertThat(details.getId()).isEqualTo(1L);
        assertThat(details.isAdmin()).isTrue();
        assertThat(details.getUsername()).isEqualTo("admin@pcstore.local");

        assertThatThrownBy(() -> service.loadUserByUsername("missing@pcstore.local"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
