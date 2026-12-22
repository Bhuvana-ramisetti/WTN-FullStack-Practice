package com.wtn.student.service;

import com.wtn.student.dto.DepartmentRequest;
import com.wtn.student.dto.DepartmentResponse;
import com.wtn.student.dto.StudentResponse;
import com.wtn.student.entity.Department;
import com.wtn.student.exception.DuplicateResourceException;
import com.wtn.student.exception.ResourceNotFoundException;
import com.wtn.student.repository.DepartmentRepository;
import com.wtn.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final StudentRepository studentRepository;
    private final StudentService studentService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             StudentRepository studentRepository,
                             StudentService studentService) {
        this.departmentRepository = departmentRepository;
        this.studentRepository = studentRepository;
        this.studentService = studentService;
    }

    public DepartmentResponse createDepartment(DepartmentRequest request) {
        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department with code '" + code + "' already exists.");
        }
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Department '" + name + "' already exists.");
        }

        Department department = new Department();
        department.setCode(code);
        department.setName(name);
        department.setHeadOfDepartment(request.getHeadOfDepartment().trim());
        department.setDescription(request.getDescription());

        return toResponse(departmentRepository.save(department));
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAllDepartments() {
        return departmentRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartmentById(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        return toResponse(department);
    }

    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));

        String code = request.getCode().trim().toUpperCase();
        String name = request.getName().trim();

        departmentRepository.findByCodeIgnoreCase(code)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Department code '" + code + "' already exists.");
                });

        departmentRepository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Department name '" + name + "' already exists.");
                });

        existing.setCode(code);
        existing.setName(name);
        existing.setHeadOfDepartment(request.getHeadOfDepartment().trim());
        existing.setDescription(request.getDescription());

        return toResponse(departmentRepository.save(existing));
    }

    public void deleteDepartment(Long id) {
        Department existing = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        departmentRepository.delete(existing);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getStudentsByDepartmentId(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
        return studentRepository.findByDepartmentIgnoreCase(department.getName())
                .stream()
                .map(studentService::toResponse)
                .toList();
    }

    private DepartmentResponse toResponse(Department dept) {
        DepartmentResponse response = new DepartmentResponse();
        response.setId(dept.getId());
        response.setCode(dept.getCode());
        response.setName(dept.getName());
        response.setHeadOfDepartment(dept.getHeadOfDepartment());
        response.setDescription(dept.getDescription());
        response.setStudentCount(studentRepository.countByDepartmentIgnoreCase(dept.getName()));
        response.setCreatedAt(dept.getCreatedAt());
        return response;
    }
}
