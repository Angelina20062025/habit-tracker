package ru.kafpin.habit_tracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import ru.kafpin.habit_tracker.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void loadUserByUsername_shouldReturnUserDetails_whenUserExistsAndActive() {
        User user = new User();
        user.setUsername("testuser");
        user.setPasswordHash("hash");
        user.setRole(Role.ROLE_USER);
        user.setIsActive(true);

        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        UserDetails details = userService.loadUserByUsername("testuser");

        assertEquals("testuser", details.getUsername());
        assertEquals("hash", details.getPassword());
        assertTrue(details.isEnabled());
        assertEquals(1, details.getAuthorities().size());
        assertEquals("ROLE_USER", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void loadUserByUsername_shouldReturnDisabledUser_whenIsActiveFalse() {
        User user = new User();
        user.setUsername("blocked");
        user.setPasswordHash("hash");
        user.setRole(Role.ROLE_USER);
        user.setIsActive(false);

        when(userRepository.findByUsername("blocked")).thenReturn(Optional.of(user));

        UserDetails details = userService.loadUserByUsername("blocked");

        assertFalse(details.isEnabled());
    }

    @Test
    void loadUserByUsername_shouldThrow_whenUserNotFound() {
        when(userRepository.findByUsername("nope")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userService.loadUserByUsername("nope"));
    }
}