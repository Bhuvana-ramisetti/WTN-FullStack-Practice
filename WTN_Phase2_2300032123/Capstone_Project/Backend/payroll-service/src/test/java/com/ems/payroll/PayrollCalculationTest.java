package com.ems.payroll;

import com.ems.payroll.entity.PayrollRecord;
import com.ems.payroll.entity.SalaryStructure;
import com.ems.payroll.service.PayrollService;
import com.ems.payroll.service.PayslipPdfService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PayrollCalculationTest {

    @Test
    void calculatesGrossAndNetSalaryWithUnpaidLeaveDeduction() {
        PayrollService service = new PayrollService(null, null, null, null, null, null);
        SalaryStructure ss = new SalaryStructure();
        ss.setEmployeeId(4L);
        ss.setEmployeeCode("EMP-1004");
        ss.setEmployeeName("John Doe");
        ss.setDepartmentName("Engineering");
        ss.setDesignation("Senior Software Engineer");
        ss.setBasicSalary(new BigDecimal("6000"));
        ss.setHra(new BigDecimal("2400"));
        ss.setTransportAllowance(new BigDecimal("350"));
        ss.setMedicalAllowance(new BigDecimal("300"));
        ss.setSpecialAllowance(new BigDecimal("650"));
        ss.setBonus(new BigDecimal("500"));
        ss.setIncentive(new BigDecimal("250"));
        ss.setProvidentFund(new BigDecimal("720"));
        ss.setProfessionalTax(new BigDecimal("200"));
        ss.setIncomeTax(new BigDecimal("850"));
        ss.setOtherDeduction(BigDecimal.ZERO);
        ss.setUnpaidLeaveDeductionRate(BigDecimal.ONE);

        // 20 working days, 17 present, 2 paid leave, 1 unpaid leave, 0 absent
        PayrollRecord r = service.calculatePayroll(ss, 11, 2026, 20, 17, 0, 2, 1, 0, BigDecimal.ZERO, true, "Admin");

        // Gross = 6000 + 2400 + (350+300+650=1300) + (500+250=750) = 10450.00
        assertEquals(new BigDecimal("10450.00"), r.getGrossSalary());
        // Daily rate for fixed earnings = (6000+2400+1300)/20 = 9700/20 = 485.00
        assertEquals(new BigDecimal("485.00"), r.getUnpaidLeaveDeduction());
        // Total deductions = 720 + 200 + 850 + 485 = 2255.00
        assertEquals(new BigDecimal("2255.00"), r.getTotalDeductions());
        // Net = 10450 - 2255 = 8195.00
        assertEquals(new BigDecimal("8195.00"), r.getNetSalary());
        assertEquals(19.0, r.getPayableDays());
    }

    @Test
    void pdfServiceGeneratesValidPdfBytes() {
        PayrollService service = new PayrollService(null, null, null, null, null, null);
        SalaryStructure ss = new SalaryStructure();
        ss.setEmployeeId(4L);
        ss.setEmployeeCode("EMP-1004");
        ss.setEmployeeName("John Doe");
        ss.setDepartmentName("Engineering");
        ss.setDesignation("Senior Software Engineer");
        ss.setBasicSalary(new BigDecimal("6000"));
        ss.setHra(new BigDecimal("2400"));
        PayrollRecord r = service.calculatePayroll(ss, 11, 2026, 20, 20, 0, 0, 0, 0, BigDecimal.ZERO, true, "Admin");

        com.ems.payroll.entity.Payslip ps = new com.ems.payroll.entity.Payslip();
        ps.setPayslipNumber("PS-202611-EMP1004");
        ps.setNetSalary(r.getNetSalary());

        PayslipPdfService pdfService = new PayslipPdfService();
        byte[] bytes = pdfService.generatePayslipPdf(ps, r);
        assertTrue(bytes.length > 1000);
        assertEquals("%PDF", new String(bytes, 0, 4));
    }

    @Test
    void calculatesOvertimePayIntoGrossAndNetSalary() {
        PayrollService service = new PayrollService(null, null, null, null, null, null);
        SalaryStructure ss = new SalaryStructure();
        ss.setEmployeeId(4L);
        ss.setBasicSalary(new BigDecimal("50000"));
        ss.setHra(new BigDecimal("20000"));
        ss.setOvertimeRatePerHour(new BigDecimal("500"));
        ss.setProvidentFund(new BigDecimal("6000"));

        // 4 hours overtime * 500 = 2000 overtime pay
        PayrollRecord r = service.calculatePayroll(ss, 12, 2026, 20, 20, 0, 0, 0, 0, 4.0, BigDecimal.ZERO, true, "Admin");
        assertEquals(new BigDecimal("2000.00"), r.getOvertimePay());
        assertEquals(new BigDecimal("72000.00"), r.getGrossSalary());
        assertEquals(new BigDecimal("66000.00"), r.getNetSalary());
    }
}
