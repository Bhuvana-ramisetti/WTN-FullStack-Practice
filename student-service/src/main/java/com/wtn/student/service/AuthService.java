
package com.wtn.student.service;

import com.wtn.student.dto.AuthResponse;
import com.wtn.student.dto.LoginRequest;
import com.wtn.student.dto.RegisterRequest;
import com.wtn.student.entity.Role;
import com.wtn.student.entity.User;
import com.wtn.student.entity.Student;
import com.wtn.student.exception.DuplicateResourceException;
import com.wtn.student.exception.ResourceNotFoundException;
import com.wtn.student.repository.StudentRepository;
import com.wtn.student.repository.UserRepository;
import com.wtn.student.security.CustomUserDetailsService;
import com.wtn.student.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final CustomUserDetailsService userDetailsService;

    public AuthService(
            UserRepository userRepository,
            StudentRepository studentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager,
            CustomUserDetailsService userDetailsService) {

        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.userDetailsService = userDetailsService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        System.out.println("========== REGISTRATION DEBUG ==========");
        System.out.println("REQUEST ROLE: " + request.getRole());

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new DuplicateResourceException(
                    "Username already taken: " + username);
        }

        if (userRepository.existsByEmailIgnoreCase(email)
                || studentRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(
                    "Email already registered: " + email);
        }

        Role role = request.getRole() != null
                ? request.getRole()
                : Role.STUDENT;

        System.out.println("ROLE TO SAVE: " + role);

        if (role == Role.ADMIN) {
            throw new IllegalArgumentException(
                    "Admin registration is not allowed");
        }

        User user = new User();

        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setRole(role);

        user.setDepartment(
                request.getDepartment() != null
                        && !request.getDepartment().isBlank()
                        ? request.getDepartment().trim()
                        : "Computer Science"
        );

        user.setActive(true);

        User saved = userRepository.save(user);

        System.out.println("SAVED USER ROLE: " + saved.getRole());
        System.out.println("========== REGISTRATION END ==========");

        if (role == Role.STUDENT) {

            Student student = new Student();

            student.setName(saved.getFullName());
            student.setEmail(saved.getEmail());
            student.setDepartment(saved.getDepartment());
            student.setMarks(0.0);
            student.setStatus("ACTIVE");
            student.setStudentCode(
                    "WTN-" + System.currentTimeMillis());

            studentRepository.save(student);
        }

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(
                        saved.getUsername());

        String token = jwtService.generateToken(
                userDetails,
                saved.getRole().name(),
                saved.getId(),
                saved.getEmail()
        );

        return toAuthResponse(saved, token);
    }

    public AuthResponse login(LoginRequest request) {

        String identifier =
                request.getUsernameOrEmail().trim();

        System.out.println("LOGIN IDENTIFIER: " + identifier);

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        identifier,
                        request.getPassword()
                )
        );

        User user = userRepository
                .findByUsernameIgnoreCaseOrEmailIgnoreCase(
                        identifier, identifier)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(
                        user.getUsername());

        String token = jwtService.generateToken(
                userDetails,
                user.getRole().name(),
                user.getId(),
                user.getEmail()
        );

        return toAuthResponse(user, token);
    }

    public AuthResponse getProfile(String username) {

        User user = userRepository
                .findByUsernameIgnoreCase(username)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found: " + username));

        return toAuthResponse(user, null);
    }

    private AuthResponse toAuthResponse(
            User user, String token) {

        return new AuthResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getDepartment(),
                user.getCreatedAt()
        );
    }
}
