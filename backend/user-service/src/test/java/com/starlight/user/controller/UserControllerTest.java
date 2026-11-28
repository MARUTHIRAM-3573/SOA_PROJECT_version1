package com.starlight.user.controller;

import com.starlight.user.dto.UserDto;
import com.starlight.user.entity.Role;
import com.starlight.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private UserDto user1;
    private UserDto user2;

    @BeforeEach
    void setUp() {
        user1 = new UserDto(1L, "alice", "alice@example.com", "Alice Smith", "1234567890", Role.GUEST, null);
        user2 = new UserDto(2L, "bob", "bob@example.com", "Bob Jones", "0987654321", Role.GUEST, null);
    }

    @Test
    @DisplayName("User can view their own profile by ID")
    void testGetUserById_AsOwner_Allowed() {
        when(userService.getUserById(1L)).thenReturn(user1);
        var auth = new UsernamePasswordAuthenticationToken("alice", "pass", List.of(new SimpleGrantedAuthority("ROLE_GUEST")));

        var response = userController.getUserById(1L, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("alice", response.getBody().getUsername());
    }

    @Test
    @DisplayName("Guest cannot view another user profile by ID (BOLA / IDOR protection)")
    void testGetUserById_AsForeignGuest_ThrowsAccessDenied() {
        when(userService.getUserById(2L)).thenReturn(user2);
        var auth = new UsernamePasswordAuthenticationToken("alice", "pass", List.of(new SimpleGrantedAuthority("ROLE_GUEST")));

        assertThrows(AccessDeniedException.class, () ->
                userController.getUserById(2L, auth));
    }

    @Test
    @DisplayName("Admin can view any user profile by ID")
    void testGetUserById_AsAdmin_Allowed() {
        when(userService.getUserById(2L)).thenReturn(user2);
        var auth = new UsernamePasswordAuthenticationToken("admin", "pass", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        var response = userController.getUserById(2L, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("bob", response.getBody().getUsername());
    }

    @Test
    @DisplayName("Staff can view any user profile by ID")
    void testGetUserById_AsStaff_Allowed() {
        when(userService.getUserById(1L)).thenReturn(user1);
        var auth = new UsernamePasswordAuthenticationToken("staff", "pass", List.of(new SimpleGrantedAuthority("ROLE_STAFF")));

        var response = userController.getUserById(1L, auth);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("alice", response.getBody().getUsername());
    }

    @Test
    @DisplayName("Admin can promote user role")
    void testUpdateUserRole_Succeeds() {
        UserDto promoted = new UserDto(1L, "alice", "alice@example.com", "Alice Smith", "1234567890", Role.STAFF, null);
        when(userService.updateUserRole(1L, Role.STAFF)).thenReturn(promoted);

        var response = userController.updateUserRole(1L, Role.STAFF);
        assertEquals(200, response.getStatusCode().value());
        assertEquals(Role.STAFF, response.getBody().getRole());
    }
}
