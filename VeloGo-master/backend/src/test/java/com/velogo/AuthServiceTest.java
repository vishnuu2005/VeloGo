package com.velogo;

import com.velogo.domain.RefreshToken;
import com.velogo.domain.User;
import com.velogo.domain.enums.Role;
import com.velogo.dto.AuthDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.UnauthorizedException;
import com.velogo.repository.*;
import com.velogo.security.JwtTokenProvider;
import com.velogo.service.AuthService;
import com.velogo.service.CaptainService;
import com.velogo.service.CorporateService;
import com.velogo.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CustomerProfileRepository customerProfileRepository;
    @Mock private CaptainProfileRepository captainProfileRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private NotificationService notificationService;
    @Mock private CaptainService captainService;
    @Mock private CorporateService corporateService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                customerProfileRepository,
                captainProfileRepository,
                vehicleRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtTokenProvider,
                notificationService,
                captainService,
                corporateService
        );
    }

    @Test
    void loginNormalizesMixedCaseEmail() {
        User user = User.builder()
                .id("u-1")
                .email("asha@velogo.com")
                .phone("9876543210")
                .passwordHash("encoded")
                .fullName("Asha")
                .role(Role.ROLE_CUSTOMER)
                .active(true)
                .build();

        when(userRepository.findByEmail("asha@velogo.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Pass1234", "encoded")).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken("u-1", "asha@velogo.com", "ROLE_CUSTOMER")).thenReturn("access-tok");
        when(jwtTokenProvider.generateRefreshToken("u-1")).thenReturn("refresh-tok");

        AuthDtos.AuthResponse res = authService.login(new AuthDtos.LoginRequest("  Asha@VeloGo.com ", "Pass1234"));

        assertEquals("access-tok", res.accessToken());
        assertEquals("refresh-tok", res.refreshToken());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshAccessTokenRotatesTokenAndRejectsExpired() {
        User user = User.builder().id("u-1").email("a@b.com").role(Role.ROLE_CUSTOMER).active(true).build();
        RefreshToken expired = RefreshToken.builder()
                .id("rt-1")
                .user(user)
                .tokenHash("old-rt")
                .expiresAt(LocalDateTime.now().minusMinutes(5))
                .revoked(false)
                .build();

        when(jwtTokenProvider.validateToken("old-rt")).thenReturn(true);
        when(refreshTokenRepository.findByTokenHashAndRevokedFalse("old-rt")).thenReturn(Optional.of(expired));

        assertThrows(UnauthorizedException.class, () -> authService.refreshAccessToken("old-rt"));
        assertTrue(expired.isRevoked());
    }

    @Test
    void registerCustomerRejectsWeakPassword() {
        AuthDtos.RegisterCustomerRequest req = new AuthDtos.RegisterCustomerRequest(
                "Asha", "a@b.com", "9876543210", "onlyletters", "FEMALE", null, null
        );
        assertThrows(BadRequestException.class, () -> authService.registerCustomer(req));
    }

    @Test
    void logoutRevokesSpecificRefreshTokenAndAllUserTokens() {
        RefreshToken rt = RefreshToken.builder().id("rt-1").tokenHash("tok-1").revoked(false).build();
        when(refreshTokenRepository.findByTokenHashAndRevokedFalse("tok-1")).thenReturn(Optional.of(rt));

        authService.logout("u-1", "tok-1");

        assertTrue(rt.isRevoked());
        verify(refreshTokenRepository).save(rt);
        verify(refreshTokenRepository).revokeAllByUserId("u-1");
    }
}
