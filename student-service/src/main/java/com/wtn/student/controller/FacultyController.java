package com.wtn.student.controller;

import com.wtn.student.dto.FacultyResponse;
import com.wtn.student.entity.Role;
import com.wtn.student.repository.UserRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private final UserRepository userRepository;

    public FacultyController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<FacultyResponse> getAllFaculty() {
        return userRepository.findByRoleAndActiveTrue(Role.FACULTY)
                .stream()
                .map(user -> new FacultyResponse(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getDepartment()
                ))
                .toList();
    }
}
