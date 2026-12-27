package com.ems.payroll.repository;

import com.ems.payroll.entity.PayrollRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PayrollRecordRepository extends JpaRepository<PayrollRecord, Long> {
    Optional<PayrollRecord> findByEmployeeIdAndPayrollMonthAndPayrollYear(Long employeeId, Integer month, Integer year);
    boolean existsByEmployeeIdAndPayrollMonthAndPayrollYear(Long employeeId, Integer month, Integer year);
    List<PayrollRecord> findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(Integer month, Integer year);
    List<PayrollRecord> findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(Long employeeId);
    List<PayrollRecord> findAllByOrderByPayrollYearDescPayrollMonthDescProcessedAtDesc();
}
