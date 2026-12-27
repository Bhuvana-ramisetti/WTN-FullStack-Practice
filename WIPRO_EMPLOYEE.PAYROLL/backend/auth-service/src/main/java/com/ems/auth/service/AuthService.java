package com.ems.auth.service;

import com.ems.auth.client.ActivityClient;
import com.ems.auth.client.EmployeeClient;
import com.ems.auth.dto.AuthDtos.*;
import com.ems.auth.entity.PasswordResetToken;
import com.ems.auth.entity.RevokedToken;
import com.ems.auth.entity.Role;
import com.ems.auth.entity.User;
import com.ems.auth.exception.ApiException;
import com.ems.auth.repository.PasswordResetTokenRepository;
import com.ems.auth.repository.RevokedTokenRepository;
import com.ems.auth.repository.UserRepository;
import com.ems.auth.security.JwtUtil;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final RevokedTokenRepository revokedTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmployeeClient employeeClient;
    private final ActivityClient activityClient;

    public AuthService(UserRepository userRepository,
                       PasswordResetTokenRepository resetTokenRepository,
                       RevokedTokenRepository revokedTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       EmployeeClient employeeClient,
                       ActivityClient activityClient) {
        this.userRepository = userRepository;
        this.resetTokenRepository = resetTokenRepository;
        this.revokedTokenRepository = revokedTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.employeeClient = employeeClient;
        this.activityClient = activityClient;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request, boolean isAdminCaller) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        Role assignedRole = Role.EMPLOYEE;
        if (isAdminCaller && request.getRole() != null) {
            assignedRole = request.getRole();
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(assignedRole);
        user.setDepartmentId(request.getDepartmentId());
        user.setEmployeeId(request.getEmployeeId());
        user.setActive(true);
        user = userRepository.save(user);

        String tempToken = jwtUtil.generateToken(user);

        // Auto-create linked Employee profile when registering a new user without employeeId
        if (user.getEmployeeId() == null && assignedRole != Role.ADMIN) {
            user = syncEmployeeProfileWithRetry(user, tempToken, request.getPhone(), request.getDesignation(), request.getDepartmentId(), assignedRole);
        }

        String finalToken = jwtUtil.generateToken(user);
        return new AuthResponse(finalToken, toResponse(user));
    }

    private User syncEmployeeProfileWithRetry(User user, String token, String phone, String designation, Long departmentId, Role assignedRole) {
        String[] parts = user.getFullName().trim().split("\\s+", 2);
        Map<String, Object> payload = new HashMap<>();
        payload.put("firstName", parts[0]);
        payload.put("lastName", parts.length > 1 ? parts[1] : "");
        payload.put("email", user.getEmail());
        payload.put("phone", phone != null ? phone.trim() : "");
        payload.put("designation", designation != null && !designation.isBlank()
                ? designation.trim()
                : (assignedRole == Role.MANAGER ? "Department Manager" : "Associate"));
        payload.put("departmentId", departmentId);
        payload.put("role", assignedRole.name());
        payload.put("userId", user.getId());

        Exception lastError = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Map<String, Object> created = employeeClient.syncEmployee("Bearer " + token, payload);
                if (created != null && created.get("id") != null) {
                    user.setEmployeeId(Long.valueOf(String.valueOf(created.get("id"))));
                    if (created.get("departmentId") != null) {
                        user.setDepartmentId(Long.valueOf(String.valueOf(created.get("departmentId"))));
                    }
                    return userRepository.save(user);
                }
            } catch (Exception ex) {
                lastError = ex;
                log.warn("EmployeeService sync attempt {} failed for {}: {}", attempt, user.getEmail(), ex.getMessage());
                if (attempt < 3) {
                    try { Thread.sleep(300L); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                }
            }
        }
        if (lastError != null) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Employee directory service is temporarily unavailable. Account could not be synchronized. Please try again.");
        }
        return user;
    }

    @Transactional
    public UserResponse syncUserEmployee(Long userId, String bearerToken) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getEmployeeId() != null) {
            return toResponse(user);
        }
        String token = (bearerToken != null && bearerToken.startsWith("Bearer "))
                ? bearerToken.substring(7)
                : jwtUtil.generateToken(user);
        user = syncEmployeeProfileWithRetry(user, token, "", null, user.getDepartmentId(), user.getRole());
        return toResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Your account has been deactivated. Contact HR administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        Role actualRole = user.getRole();
        if (actualRole == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No role is assigned to this account. Contact HR administrator.");
        }

        // Validate optional selected role from the login form against the authenticated backend role.
        // The backend database role is ALWAYS the source of truth.
        if (request.getRole() != null && !request.getRole().isBlank()) {
            String normalizedRequested = request.getRole().trim().toUpperCase().replaceFirst("^ROLE_", "");
            if (!actualRole.name().equals(normalizedRequested)) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        "Role mismatch: your account is registered as " + actualRole.name() +
                        ", not " + normalizedRequested + ". Please select " + actualRole.name() + " to sign in."
                );
            }
        }

        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        String token = jwtUtil.generateToken(user);
        recordActivity(token, user, "LOGIN", user.getFullName() + " logged in", "Role: " + user.getRole().name());
        return new AuthResponse(token, toResponse(user));
    }

    @Transactional
    public void logout(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.substring(7);
            String hash = jwtUtil.hashToken(token);
            if (!revokedTokenRepository.existsByTokenHash(hash)) {
                revokedTokenRepository.save(new RevokedToken(hash));
            }
            try {
                Claims claims = jwtUtil.parseClaims(token);
                String email = claims.getSubject();
                userRepository.findByEmailIgnoreCase(email).ifPresent(u ->
                    recordActivity(authorizationHeader.startsWith("Bearer ") ? token : null, u, "LOGOUT", u.getFullName() + " logged out", "Session ended")
                );
            } catch (Exception ignored) {}
        }
    }

    @Transactional
    public Map<String, Object> forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No account found with that email address"));

        String resetToken = UUID.randomUUID().toString();
        PasswordResetToken entity = new PasswordResetToken();
        entity.setToken(resetToken);
        entity.setEmail(user.getEmail());
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        entity.setUsed(false);
        resetTokenRepository.save(entity);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Password reset token generated successfully (valid for 30 minutes).");
        response.put("email", user.getEmail());
        response.put("resetToken", resetToken);
        response.put("expiresAt", entity.getExpiresAt().toString());
        return response;
    }

    @Transactional
    public Map<String, String> resetPassword(ResetPasswordRequest request) {
        PasswordResetToken token = resetTokenRepository.findByToken(request.getToken().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid password reset token"));

        if (token.isUsed()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This reset token has already been used");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This reset token has expired. Please request a new one.");
        }

        User user = userRepository.findByEmailIgnoreCase(token.getEmail())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User account not found"));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        token.setUsed(true);
        resetTokenRepository.save(token);

        return Map.of("message", "Password has been reset successfully. You may now log in.");
    }

    @Transactional
    public Map<String, String> changePassword(String email, ChangePasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        return Map.of("message", "Password changed successfully");
    }

    public Map<String, Object> validateToken(String token) {
        if (token == null || token.isBlank()) {
            return Map.of("valid", false);
        }
        String raw = token.startsWith("Bearer ") ? token.substring(7) : token;
        if (!jwtUtil.isValid(raw) || revokedTokenRepository.existsByTokenHash(jwtUtil.hashToken(raw))) {
            return Map.of("valid", false);
        }
        Claims claims = jwtUtil.parseClaims(raw);
        Map<String, Object> map = new HashMap<>();
        map.put("valid", true);
        map.put("email", claims.getSubject());
        map.put("userId", claims.get("userId"));
        map.put("role", claims.get("role"));
        map.put("employeeId", claims.get("employeeId"));
        map.put("departmentId", claims.get("departmentId"));
        return map;
    }

    public UserResponse getMe(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toResponse(user);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserStatusRequest req, String bearerToken, String callerEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (req.getActive() != null && !req.getActive() && callerEmail != null && user.getEmail().equalsIgnoreCase(callerEmail)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own active Admin account.");
        }
        Role oldRole = user.getRole();
        boolean oldActive = user.isActive();
        Long oldDept = user.getDepartmentId();
        if (req.getActive() != null) user.setActive(req.getActive());
        if (req.getRole() != null) user.setRole(req.getRole());
        if (req.getDepartmentId() != null) user.setDepartmentId(req.getDepartmentId());
        if (req.getEmployeeId() != null) user.setEmployeeId(req.getEmployeeId());
        user = userRepository.save(user);
        if (user.getEmployeeId() != null) {
            if (req.getRole() != null && req.getRole() != oldRole) {
                try {
                    employeeClient.syncRole(bearerToken, user.getEmployeeId(), user.getRole().name());
                } catch (Exception ex) {
                    log.warn("EmployeeService role sync skipped for {}: {}", user.getEmail(), ex.getMessage());
                }
            }
            if (req.getActive() != null && req.getActive() != oldActive) {
                try {
                    employeeClient.syncStatus(bearerToken, user.getEmployeeId(), user.isActive() ? "ACTIVE" : "INACTIVE");
                } catch (Exception ex) {
                    log.warn("EmployeeService status sync skipped for {}: {}", user.getEmail(), ex.getMessage());
                }
            }
            if (req.getDepartmentId() != null && !Objects.equals(oldDept, req.getDepartmentId())) {
                try {
                    employeeClient.syncDepartment(bearerToken, user.getEmployeeId(), req.getDepartmentId());
                } catch (Exception ex) {
                    log.warn("EmployeeService department sync skipped for {}: {}", user.getEmail(), ex.getMessage());
                }
            }
        }
        return toResponse(user);
    }

    private void recordActivity(String rawToken, User user, String actionType, String summary, String details) {
        if (activityClient == null) return;
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("employeeId", user.getEmployeeId());
            payload.put("employeeName", user.getFullName());
            payload.put("departmentId", user.getDepartmentId());
            payload.put("actorRole", user.getRole().name());
            payload.put("actionType", actionType);
            payload.put("summary", summary);
            payload.put("details", details);
            String auth = rawToken != null ? "Bearer " + rawToken : null;
            activityClient.record(auth, payload);
        } catch (Exception ex) {
            log.debug("Activity log skipped ({}): {}", actionType, ex.getMessage());
        }
    }

    @Transactional
    public void syncEmployeeStatus(Long employeeId, boolean active) {
        userRepository.findByEmployeeId(employeeId).ifPresent(user -> {
            user.setActive(active);
            userRepository.save(user);
        });
    }

    @Transactional
    public void syncEmployeeDepartment(Long employeeId, Long departmentId) {
        userRepository.findByEmployeeId(employeeId).ifPresent(user -> {
            user.setDepartmentId(departmentId);
            userRepository.save(user);
        });
    }

    public UserResponse toResponse(User u) {
        UserResponse r = new UserResponse();
        r.setId(u.getId());
        r.setFullName(u.getFullName());
        r.setEmail(u.getEmail());
        r.setRole(u.getRole());
        r.setEmployeeId(u.getEmployeeId());
        r.setDepartmentId(u.getDepartmentId());
        r.setActive(u.isActive());
        r.setCreatedAt(u.getCreatedAt());
        r.setLastLoginAt(u.getLastLoginAt());
        return r;
    }
}
