package com.ems.auth;

import com.ems.auth.client.ActivityClient;
import com.ems.auth.client.EmployeeClient;
import com.ems.auth.dto.AuthDtos.AuthResponse;
import com.ems.auth.dto.AuthDtos.LoginRequest;
import com.ems.auth.entity.Role;
import com.ems.auth.entity.User;
import com.ems.auth.exception.ApiException;
import com.ems.auth.repository.PasswordResetTokenRepository;
import com.ems.auth.repository.RevokedTokenRepository;
import com.ems.auth.repository.UserRepository;
import com.ems.auth.security.JwtUtil;
import com.ems.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private AuthService authService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        PasswordResetTokenRepository resetRepo = mock(PasswordResetTokenRepository.class);
        RevokedTokenRepository revokedRepo = mock(RevokedTokenRepository.class);
        EmployeeClient employeeClient = mock(EmployeeClient.class);
        ActivityClient activityClient = mock(ActivityClient.class);
        passwordEncoder = new BCryptPasswordEncoder();
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "jwtSecret", "EMS_SUPER_SECRET_KEY_FOR_JWT_SIGNING_2026_MUST_BE_AT_LEAST_256_BITS_LONG_SECURE");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3600000L);
        authService = new AuthService(userRepository, resetRepo, revokedRepo, passwordEncoder, jwtUtil, employeeClient, activityClient);
    }

    @Test
    void loginWithValidCredentialsReturnsJwt() {
        User user = new User();
        user.setId(1L);
        user.setFullName("John Doe");
        user.setEmail("john.doe@company.com");
        user.setPassword(passwordEncoder.encode("Employee@123"));
        user.setRole(Role.EMPLOYEE);
        user.setEmployeeId(4L);
        user.setDepartmentId(1L);
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("john.doe@company.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        LoginRequest req = new LoginRequest();
        req.setEmail("john.doe@company.com");
        req.setPassword("Employee@123");

        AuthResponse res = authService.login(req);
        assertNotNull(res.getToken());
        assertEquals("Bearer", res.getTokenType());
        assertEquals("EMPLOYEE", res.getUser().getRole().name());
    }

    @Test
    void loginWithWrongPasswordThrowsUnauthorized() {
        User user = new User();
        user.setEmail("john.doe@company.com");
        user.setPassword(passwordEncoder.encode("Employee@123"));
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("john.doe@company.com")).thenReturn(Optional.of(user));

        LoginRequest req = new LoginRequest();
        req.setEmail("john.doe@company.com");
        req.setPassword("WrongPass");

        assertThrows(ApiException.class, () -> authService.login(req));
    }

    @Test
    void managerLoginWithMatchingRoleReturnsManagerJwt() {
        User user = new User();
        user.setId(2L);
        user.setFullName("Marcus Vance");
        user.setEmail("manager.eng@company.com");
        user.setPassword(passwordEncoder.encode("Manager@123"));
        user.setRole(Role.MANAGER);
        user.setEmployeeId(2L);
        user.setDepartmentId(1L);
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("manager.eng@company.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        LoginRequest req = new LoginRequest();
        req.setEmail("manager.eng@company.com");
        req.setPassword("Manager@123");
        req.setRole("MANAGER");

        AuthResponse res = authService.login(req);
        assertEquals("MANAGER", res.getUser().getRole().name());
        assertNotNull(res.getToken());
    }

    @Test
    void loginWithMismatchedRoleThrowsForbidden() {
        User manager = new User();
        manager.setId(2L);
        manager.setFullName("Marcus Vance");
        manager.setEmail("manager.eng@company.com");
        manager.setPassword(passwordEncoder.encode("Manager@123"));
        manager.setRole(Role.MANAGER);
        manager.setActive(true);

        when(userRepository.findByEmailIgnoreCase("manager.eng@company.com")).thenReturn(Optional.of(manager));

        LoginRequest wrongAdmin = new LoginRequest();
        wrongAdmin.setEmail("manager.eng@company.com");
        wrongAdmin.setPassword("Manager@123");
        wrongAdmin.setRole("ADMIN");

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(wrongAdmin));
        assertEquals(403, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("MANAGER"));

        User employee = new User();
        employee.setId(4L);
        employee.setFullName("John Doe");
        employee.setEmail("john.doe@company.com");
        employee.setPassword(passwordEncoder.encode("Employee@123"));
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);

        when(userRepository.findByEmailIgnoreCase("john.doe@company.com")).thenReturn(Optional.of(employee));

        LoginRequest wrongMgr = new LoginRequest();
        wrongMgr.setEmail("john.doe@company.com");
        wrongMgr.setPassword("Employee@123");
        wrongMgr.setRole("MANAGER");

        ApiException ex2 = assertThrows(ApiException.class, () -> authService.login(wrongMgr));
        assertEquals(403, ex2.getStatus().value());
        assertTrue(ex2.getMessage().contains("EMPLOYEE"));
    }
}
