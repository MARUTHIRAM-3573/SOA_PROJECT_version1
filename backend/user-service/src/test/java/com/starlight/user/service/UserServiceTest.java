package com.starlight.user.service;

import com.starlight.user.dto.*;
import com.starlight.user.entity.Role;
import com.starlight.user.entity.User;
import com.starlight.user.exception.ConflictException;
import com.starlight.user.exception.ResourceNotFoundException;
import com.starlight.user.repository.UserRepository;
import com.starlight.user.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtUtil jwtUtil;

    private AuthService authService;
    private UserService userService;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, authenticationManager, jwtUtil);
        userService = new UserService(userRepository);

        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setUsername("testuser");
        sampleUser.setEmail("testuser@example.com");
        sampleUser.setPassword("$2a$10$mockHashedPassword");
        sampleUser.setFullName("Test User");
        sampleUser.setRole(Role.GUEST);
    }

    @Test
    @DisplayName("User Registration: Successfully hashes password and registers user")
    void testRegisterUser_Success() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("newuser");
        request.setEmail("newuser@example.com");
        request.setPassword("password123");
        request.setFullName("New User");
        request.setRole(Role.GUEST);

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("$2a$10$mockHashedPassword");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(jwtUtil.generateToken(any(User.class))).thenReturn("mock.jwt.token");

        AuthResponse response = authService.register(request);

        assertNotNull(response);
        assertEquals("mock.jwt.token", response.getToken());
        assertEquals("newuser", response.getUser().getUsername());
        verify(passwordEncoder, times(1)).encode("password123");
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    @DisplayName("User Registration: Duplicate username throws ConflictException (409)")
    void testRegisterUser_DuplicateUsername_ThrowsConflict() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setEmail("other@example.com");

        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                authService.register(request)
        );
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("User Login: Successful credential validation generates signed JWT")
    void testLogin_Success() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("testuser");
        request.setPassword("password123");

        when(userRepository.findByUsernameOrEmail("testuser", "testuser")).thenReturn(Optional.of(sampleUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(null);
        when(jwtUtil.generateToken(sampleUser)).thenReturn("mock.signed.jwt");

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mock.signed.jwt", response.getToken());
        assertEquals("testuser", response.getUser().getUsername());
        verify(authenticationManager, times(1)).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    @DisplayName("User Login: Incorrect password throws BadCredentialsException (401)")
    void testLogin_InvalidPassword_ThrowsBadCredentials() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("testuser");
        request.setPassword("wrongpassword");

        when(userRepository.findByUsernameOrEmail("testuser", "testuser")).thenReturn(Optional.of(sampleUser));
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () ->
                authService.login(request)
        );
    }

    @Test
    @DisplayName("User Retrieval: Fetch user by ID returns DTO without exposing password")
    void testGetUserById_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));

        UserDto dto = userService.getUserById(1L);

        assertNotNull(dto);
        assertEquals("testuser", dto.getUsername());
        assertEquals("testuser@example.com", dto.getEmail());
    }

    @Test
    @DisplayName("User Retrieval: Non-existent ID throws ResourceNotFoundException (404)")
    void testGetUserById_NotFound() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                userService.getUserById(999L)
        );
    }

    @Test
    @DisplayName("JWT Validation: Verifies generation and claim extraction logic directly")
    void testJwtUtil_TokenLifecycle() {
        JwtUtil directJwt = new JwtUtil(
                "StarlightStaysSecretKeyForJWTSigningUniversityProject2026SecureKey!",
                3600000
        );

        String token = directJwt.generateToken(sampleUser);
        assertNotNull(token);

        String username = directJwt.extractUsername(token);
        assertEquals("testuser", username);

        Long userId = directJwt.extractUserId(token);
        assertEquals(1L, userId);

        String role = directJwt.extractRole(token);
        assertEquals("GUEST", role);

        assertTrue(directJwt.isTokenValid(token, "testuser"));
        assertFalse(directJwt.isTokenValid(token, "imposter"));
    }

    @Test
    @DisplayName("Phase 1 Security: Registration with 'role: ADMIN' strictly forces GUEST (Privilege Escalation Prevention)")
    void testRegisterUser_PrivilegeEscalationAttempt_AlwaysAssignsGuest() {
        RegisterRequest maliciousRequest = new RegisterRequest();
        maliciousRequest.setUsername("mallory");
        maliciousRequest.setEmail("mallory@example.com");
        maliciousRequest.setPassword("secretPass123");
        maliciousRequest.setFullName("Mallory Hacker");
        maliciousRequest.setRole(Role.ADMIN); // Attempting privilege escalation

        when(userRepository.existsByUsername("mallory")).thenReturn(false);
        when(userRepository.existsByEmail("mallory@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secretPass123")).thenReturn("$2a$10$encodedHash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(3L);
            return u;
        });
        when(jwtUtil.generateToken(any(User.class))).thenReturn("mock.guest.token");

        AuthResponse response = authService.register(maliciousRequest);

        assertNotNull(response);
        // CRITICAL ASSERTION: The assigned role MUST be GUEST, completely ignoring the requested ADMIN role!
        assertEquals(Role.GUEST, response.getUser().getRole());
        verify(userRepository).save(argThat(user -> user.getRole() == Role.GUEST));
    }

    @Test
    @DisplayName("Phase 1 Security: Password is never exposed in UserDto or AuthResponse")
    void testRegisterUser_PasswordNotExposedInDto() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("safeguest");
        request.setEmail("safeguest@example.com");
        request.setPassword("plainSecret123");
        request.setFullName("Safe Guest");

        when(userRepository.existsByUsername("safeguest")).thenReturn(false);
        when(userRepository.existsByEmail("safeguest@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plainSecret123")).thenReturn("$2a$10$hashedSecurely");
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(4L);
            return u;
        });
        when(jwtUtil.generateToken(any(User.class))).thenReturn("mock.jwt.token");

        AuthResponse response = authService.register(request);

        assertNotNull(response.getUser());
        assertEquals("safeguest", response.getUser().getUsername());
        // Verify UserDto class has no getPassword method or password field
        assertDoesNotThrow(() -> {
            boolean hasPasswordField = false;
            for (java.lang.reflect.Field field : UserDto.class.getDeclaredFields()) {
                if (field.getName().equalsIgnoreCase("password")) {
                    hasPasswordField = true;
                }
            }
            assertFalse(hasPasswordField, "UserDto must not contain any password field");
        });
    }

    @Test
    @DisplayName("Phase 1 Security: Login with non-existent username throws UsernameNotFoundException")
    void testLogin_UserNotFound_ThrowsException() {
        LoginRequest request = new LoginRequest();
        request.setUsernameOrEmail("ghostuser");
        request.setPassword("password123");

        when(userRepository.findByUsernameOrEmail("ghostuser", "ghostuser")).thenReturn(Optional.empty());

        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class, () ->
                authService.login(request)
        );
    }

    @Test
    @DisplayName("Phase 1 Security: Administrative role assignment succeeds via UserService")
    void testUpdateUserRole_AdminOperation_Success() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserDto updated = userService.updateUserRole(1L, Role.STAFF);

        assertNotNull(updated);
        assertEquals(Role.STAFF, updated.getRole());
        assertEquals(Role.STAFF, sampleUser.getRole());
        verify(userRepository, times(1)).save(sampleUser);
    }
}
