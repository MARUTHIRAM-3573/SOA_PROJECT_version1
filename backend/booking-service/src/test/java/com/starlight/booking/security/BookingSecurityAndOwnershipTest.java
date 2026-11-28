package com.starlight.booking.security;

import com.starlight.booking.controller.BookingController;
import com.starlight.booking.dto.BookingCreateRequest;
import com.starlight.booking.dto.BookingResponseDto;
import com.starlight.booking.exception.ForbiddenAccessException;
import com.starlight.booking.exception.UnauthorizedException;
import com.starlight.booking.service.BookingService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingSecurityAndOwnershipTest {

    private static final String JWT_SECRET = "StarlightStaysSecretKeyForJWTSigningUniversityProject2026SecureKey!";
    private static final String GATEWAY_SECRET = "StarlightInternalGatewayTrustToken2026Secure!";

    @Mock
    private BookingService bookingService;

    @InjectMocks
    private BookingController bookingController;

    private JwtTokenValidator jwtTokenValidator;
    private SecurityInterceptor securityInterceptor;

    @BeforeEach
    void setUp() {
        jwtTokenValidator = new JwtTokenValidator(JWT_SECRET);
        securityInterceptor = new SecurityInterceptor(jwtTokenValidator, GATEWAY_SECRET);
        UserContext.clear();
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private String generateToken(Long userId, String username, String role, long validityMs) {
        SecretKey key = Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .subject(username)
                .claims(Map.of("userId", userId, "role", role))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + validityMs))
                .signWith(key)
                .compact();
    }

    @Test
    @DisplayName("Interceptor rejects direct protected call when Authorization and Gateway auth are missing")
    void testDirectAccess_MissingAuth_Rejected() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(UnauthorizedException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("Interceptor rejects forged client headers on direct call")
    void testDirectAccess_ForgedHeaders_Rejected() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/1");
        // Attacker attempts to pass X-User-Role: ADMIN without valid X-Gateway-Auth or Bearer token
        request.addHeader("X-User-Id", "999");
        request.addHeader("X-User-Role", "ADMIN");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(UnauthorizedException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
        assertNull(UserContext.getCurrentUser());
    }

    @Test
    @DisplayName("Interceptor accepts direct call with valid Bearer JWT")
    void testDirectAccess_ValidJwt_Accepted() {
        String token = generateToken(10L, "alice", "GUEST", 3600000);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/user/10");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertNotNull(UserContext.getCurrentUser());
        assertEquals(10L, UserContext.getUserId());
        assertEquals("GUEST", UserContext.getRole());
    }

    @Test
    @DisplayName("Interceptor trusts headers when accompanied by valid Gateway internal secret")
    void testGatewayForwardedCall_Trusted() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/user/5");
        request.addHeader("X-Gateway-Auth", GATEWAY_SECRET);
        request.addHeader("X-User-Id", "5");
        request.addHeader("X-User-Name", "bob");
        request.addHeader("X-User-Role", "GUEST");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertEquals(5L, UserContext.getUserId());
        assertEquals("bob", UserContext.getUsername());
        assertEquals("GUEST", UserContext.getRole());
    }

    @Test
    @DisplayName("Interceptor permits public availability search without authentication")
    void testPublicAvailabilityEndpoint_PermittedWithoutAuth() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/availability");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
    }

    @Test
    @DisplayName("Guest cannot create booking for a different userId (BOLA / IDOR protection)")
    void testCreateBooking_AsGuestForOtherUser_Forbidden() {
        UserContext.setCurrentUser(100L, "guest1", "GUEST");

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(200L); // Tampered ID
        request.setPropertyId(1L);
        request.setRoomId(101L);
        request.setRoomTypeId(1L);
        request.setCheckInDate(LocalDate.now().plusDays(2));
        request.setCheckOutDate(LocalDate.now().plusDays(5));

        assertThrows(ForbiddenAccessException.class, () ->
                bookingController.createBooking(request));
        verify(bookingService, never()).createBooking(any());
    }

    @Test
    @DisplayName("Guest can create booking for their own authenticated userId")
    void testCreateBooking_AsGuestForSelf_Allowed() {
        UserContext.setCurrentUser(100L, "guest1", "GUEST");

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(100L); // Matches authenticated ID
        request.setPropertyId(1L);
        request.setRoomId(101L);
        request.setRoomTypeId(1L);
        request.setCheckInDate(LocalDate.now().plusDays(2));
        request.setCheckOutDate(LocalDate.now().plusDays(5));

        BookingResponseDto mockResponse = new BookingResponseDto();
        mockResponse.setId(1L);
        mockResponse.setUserId(100L);
        when(bookingService.createBooking(any())).thenReturn(mockResponse);

        var response = bookingController.createBooking(request);
        assertEquals(201, response.getStatusCode().value());
        assertEquals(100L, response.getBody().getUserId());
    }

    @Test
    @DisplayName("Guest cannot view booking belonging to another user")
    void testGetBookingById_AsGuestForOtherUser_Forbidden() {
        UserContext.setCurrentUser(100L, "guest1", "GUEST");

        BookingResponseDto foreignBooking = new BookingResponseDto();
        foreignBooking.setId(55L);
        foreignBooking.setUserId(999L); // Belongs to user 999
        when(bookingService.getBookingById(55L)).thenReturn(foreignBooking);

        assertThrows(ForbiddenAccessException.class, () ->
                bookingController.getBookingById(55L));
    }

    @Test
    @DisplayName("Guest cannot cancel booking belonging to another user")
    void testCancelBooking_AsGuestForOtherUser_Forbidden() {
        UserContext.setCurrentUser(100L, "guest1", "GUEST");

        BookingResponseDto foreignBooking = new BookingResponseDto();
        foreignBooking.setId(77L);
        foreignBooking.setUserId(888L); // Belongs to user 888
        when(bookingService.getBookingById(77L)).thenReturn(foreignBooking);

        assertThrows(ForbiddenAccessException.class, () ->
                bookingController.cancelBooking(77L, "Changed plans"));
        verify(bookingService, never()).cancelBooking(eq(77L), any());
    }

    @Test
    @DisplayName("Staff or Admin can view and cancel any booking")
    void testCancelBooking_AsAdminOrStaff_Allowed() {
        UserContext.setCurrentUser(1L, "admin", "ADMIN");

        BookingResponseDto userBooking = new BookingResponseDto();
        userBooking.setId(88L);
        userBooking.setUserId(500L);
        when(bookingService.getBookingById(88L)).thenReturn(userBooking);
        when(bookingService.cancelBooking(eq(88L), any())).thenReturn(userBooking);

        var response = bookingController.cancelBooking(88L, "Admin override");
        assertEquals(200, response.getStatusCode().value());
        verify(bookingService, times(1)).cancelBooking(eq(88L), any());
    }

    @Test
    @DisplayName("Guest cannot retrieve full booking roster")
    void testGetAllBookings_AsGuest_Forbidden() {
        UserContext.setCurrentUser(100L, "guest1", "GUEST");

        assertThrows(ForbiddenAccessException.class, () ->
                bookingController.getAllBookings());
        verify(bookingService, never()).getAllBookings();
    }

    @Test
    @DisplayName("Staff can retrieve full booking roster")
    void testGetAllBookings_AsStaff_Allowed() {
        UserContext.setCurrentUser(2L, "staff1", "STAFF");
        when(bookingService.getAllBookings()).thenReturn(List.of(new BookingResponseDto()));

        var response = bookingController.getAllBookings();
        assertEquals(200, response.getStatusCode().value());
        assertEquals(1, response.getBody().size());
    }

    @Test
    @DisplayName("Regression: Token signed with shared project key validates directly in booking-service")
    void testDirectAccess_SharedProjectKey_ValidatesSuccessfully() {
        String token = generateToken(42L, "guest_jane", "GUEST", 86400000);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/user/42");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = securityInterceptor.preHandle(request, response, new Object());
        assertTrue(allowed);
        assertEquals(42L, UserContext.getUserId());
        assertEquals("guest_jane", UserContext.getUsername());
        assertEquals("GUEST", UserContext.getRole());
    }

    @Test
    @DisplayName("Regression: Tampered or invalid JWT signature is rejected directly in booking-service")
    void testDirectAccess_TamperedToken_Rejected() {
        String token = generateToken(42L, "guest_jane", "GUEST", 86400000);
        String tamperedToken = token.substring(0, token.length() - 6) + "xxxxxx";
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/bookings/user/42");
        request.addHeader("Authorization", "Bearer " + tamperedToken);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThrows(UnauthorizedException.class, () ->
                securityInterceptor.preHandle(request, response, new Object()));
    }

    @Test
    @DisplayName("Regression: Guest booking enforces user ID from verified token claims")
    void testCreateBooking_EnforcesTokenUserId() {
        UserContext.setCurrentUser(77L, "verified_guest", "GUEST");

        BookingCreateRequest request = new BookingCreateRequest();
        request.setUserId(null); // Client did not provide or omitted userId
        request.setPropertyId(1L);
        request.setRoomId(101L);
        request.setRoomTypeId(1L);
        request.setCheckInDate(LocalDate.now().plusDays(1));
        request.setCheckOutDate(LocalDate.now().plusDays(3));

        BookingResponseDto mockResponse = new BookingResponseDto();
        mockResponse.setId(10L);
        mockResponse.setUserId(77L);
        when(bookingService.createBooking(any())).thenReturn(mockResponse);

        var response = bookingController.createBooking(request);
        assertEquals(201, response.getStatusCode().value());
        assertEquals(77L, request.getUserId()); // Enforced on request object
    }
}
