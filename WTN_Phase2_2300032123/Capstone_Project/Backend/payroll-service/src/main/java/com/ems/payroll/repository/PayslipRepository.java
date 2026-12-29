package com.ems.payroll.repository;

import com.ems.payroll.entity.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    Optional<Payslip> findByPayrollRecordId(Long payrollRecordId);
    List<Payslip> findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(Long employeeId);
    List<Payslip> findByPayrollMonthAndPayrollYearOrderByEmployeeNameAsc(Integer month, Integer year);
    List<Payslip> findAllByOrderByPayrollYearDescPayrollMonthDescGeneratedAtDesc();
}
