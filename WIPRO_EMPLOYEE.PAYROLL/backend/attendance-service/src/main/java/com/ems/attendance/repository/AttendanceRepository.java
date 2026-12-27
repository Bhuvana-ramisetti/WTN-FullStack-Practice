package com.ems.attendance.repository;

import com.ems.attendance.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);
    List<Attendance> findByEmployeeIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(Long employeeId, LocalDate start, LocalDate end);
    List<Attendance> findByAttendanceDateBetweenOrderByAttendanceDateDesc(LocalDate start, LocalDate end);
    List<Attendance> findByDepartmentIdAndAttendanceDateBetweenOrderByAttendanceDateDesc(Long departmentId, LocalDate start, LocalDate end);
    List<Attendance> findByAttendanceDate(LocalDate date);
}
