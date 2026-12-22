package com.company.project.auth.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * FILE ROLE: Unit tests for UserService profile lookup and missing-user handling.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void returnsMappedUserResponseWhenFound() {
        UUID id = UUID.randomUUID();
        AppUser user = new AppUser("ada@example.com", "Ada Lovelace", "{bcrypt}secret", Role.USER);
        ReflectionTestUtils.setField(user, "id", id);
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        UserResponse response = userService.getById(id);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.email()).isEqualTo("ada@example.com");
        assertThat(response.fullName()).isEqualTo("Ada Lovelace");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void throwsUserNotFoundWhenIdDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(id)).isInstanceOf(UserNotFoundException.class);
    }
}
