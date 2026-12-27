package com.ems.payroll.service;

import com.ems.payroll.entity.PayrollRecord;
import com.ems.payroll.entity.Payslip;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Month;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

@Service
public class PayslipPdfService {

    @Value("${company.name:Wipro Limited}")
    private String companyName = "Wipro Limited";

    @Value("${company.address:Doddakannelli, Sarjapur Road, Bengaluru - 560035, Karnataka, India}")
    private String companyAddress = "Doddakannelli, Sarjapur Road, Bengaluru - 560035, Karnataka, India";

    @Value("${company.email:payroll@wipro.com}")
    private String companyEmail = "payroll@wipro.com";

    private static final Color BRAND_DARK = new Color(30, 27, 75);    // Deep Indigo
    private static final Color BRAND_PURPLE = new Color(91, 33, 182); // Wipro-inspired Purple
    private static final Color SOFT_BG = new Color(245, 243, 255);
    private static final Color BORDER = new Color(221, 214, 254);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color GREEN_BG = new Color(236, 253, 245);
    private static final Color GREEN_TEXT = new Color(6, 95, 70);

    public byte[] generatePayslipPdf(Payslip payslip, PayrollRecord record) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, out);
            doc.open();

            String period = Month.of(record.getPayrollMonth()).getDisplayName(TextStyle.FULL, Locale.ENGLISH)
                    + " " + record.getPayrollYear();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.WHITE);
            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, new Color(224, 231, 255));
            Font badgeFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
            Font labelFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, MUTED);
            Font valueFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, BRAND_DARK);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE);
            Font rowFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(30, 41, 59));
            Font rowBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, BRAND_DARK);

            // Header Banner
            PdfPTable header = new PdfPTable(2);
            header.setWidthPercentage(100);
            header.setWidths(new float[]{68, 32});
            PdfPCell brandCell = new PdfPCell();
            brandCell.setBackgroundColor(BRAND_DARK);
            brandCell.setPadding(16);
            brandCell.setBorder(Rectangle.NO_BORDER);
            brandCell.addElement(new Paragraph(companyName.toUpperCase(), titleFont));
            brandCell.addElement(new Paragraph(companyAddress + "  |  " + companyEmail, subTitleFont));
            header.addCell(brandCell);

            PdfPCell slipCell = new PdfPCell();
            slipCell.setBackgroundColor(BRAND_PURPLE);
            slipCell.setPadding(16);
            slipCell.setBorder(Rectangle.NO_BORDER);
            slipCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            Paragraph p1 = new Paragraph("PAYSLIP", badgeFont);
            p1.setAlignment(Element.ALIGN_RIGHT);
            Paragraph p2 = new Paragraph(period.toUpperCase(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(237, 233, 254)));
            p2.setAlignment(Element.ALIGN_RIGHT);
            Paragraph p3 = new Paragraph("# " + payslip.getPayslipNumber(), subTitleFont);
            p3.setAlignment(Element.ALIGN_RIGHT);
            slipCell.addElement(p1);
            slipCell.addElement(p2);
            slipCell.addElement(p3);
            header.addCell(slipCell);
            doc.add(header);

            doc.add(new Paragraph(" "));

            // Employee Details Grid
            PdfPTable info = new PdfPTable(4);
            info.setWidthPercentage(100);
            info.setWidths(new float[]{22, 28, 22, 28});
            addInfoPair(info, "EMPLOYEE NAME", safe(record.getEmployeeName()), "EMPLOYEE ID", safe(record.getEmployeeCode()), labelFont, valueFont);
            addInfoPair(info, "DESIGNATION", safe(record.getDesignation()), "DEPARTMENT", safe(record.getDepartmentName()), labelFont, valueFont);
            addInfoPair(info, "PAY PERIOD", period, "PAYMENT STATUS", safe(record.getStatus()), labelFont, valueFont);
            String genDate = payslip.getGeneratedAt() != null
                    ? payslip.getGeneratedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                    : "-";
            addInfoPair(info, "GENERATED DATE", genDate, "PAYSLIP REF", safe(payslip.getPayslipNumber()), labelFont, valueFont);
            doc.add(info);

            doc.add(new Paragraph(" "));

            // Attendance & Leave Summary Bar
            PdfPTable att = new PdfPTable(7);
            att.setWidthPercentage(100);
            addStatBox(att, "WORKING DAYS", String.valueOf(record.getTotalWorkingDays()), labelFont, valueFont);
            addStatBox(att, "PRESENT", fmt(record.getPresentDays()), labelFont, valueFont);
            addStatBox(att, "HALF DAYS", fmt(record.getHalfDays()), labelFont, valueFont);
            addStatBox(att, "PAID LEAVE", String.valueOf(record.getPaidLeaveDays()), labelFont, valueFont);
            addStatBox(att, "UNPAID LEAVE", String.valueOf(record.getUnpaidLeaveDays()), labelFont, valueFont);
            addStatBox(att, "ABSENT", fmt(record.getAbsentDays()), labelFont, valueFont);
            addStatBox(att, "PAYABLE DAYS", fmt(record.getPayableDays()), labelFont, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, GREEN_TEXT));
            doc.add(att);

            doc.add(new Paragraph(" "));

            // Earnings vs Deductions Side-by-Side
            PdfPTable main = new PdfPTable(2);
            main.setWidthPercentage(100);
            main.setWidths(new float[]{50, 50});

            PdfPTable earnings = new PdfPTable(2);
            earnings.setWidthPercentage(100);
            earnings.setWidths(new float[]{68, 32});
            addSectionHeader(earnings, "EARNINGS", sectionFont);
            addSectionHeader(earnings, "AMOUNT (INR)", sectionFont, Element.ALIGN_RIGHT);
            addMoneyRow(earnings, "Basic Salary", record.getBasicSalary(), rowFont, false);
            addMoneyRow(earnings, "House Rent Allowance (HRA)", record.getHra(), rowFont, true);
            addMoneyRow(earnings, "Transport Allowance", record.getTransportAllowance(), rowFont, false);
            addMoneyRow(earnings, "Medical Allowance", record.getMedicalAllowance(), rowFont, true);
            addMoneyRow(earnings, "Special Allowance", record.getSpecialAllowance(), rowFont, false);
            addMoneyRow(earnings, "Bonuses & Overtime", (record.getBonuses() == null ? BigDecimal.ZERO : record.getBonuses()).add(record.getOvertimePay() == null ? BigDecimal.ZERO : record.getOvertimePay()), rowFont, true);
            addTotalRow(earnings, "GROSS SALARY", record.getGrossSalary(), rowBold);

            PdfPTable deductions = new PdfPTable(2);
            deductions.setWidthPercentage(100);
            deductions.setWidths(new float[]{68, 32});
            addSectionHeader(deductions, "DEDUCTIONS", sectionFont);
            addSectionHeader(deductions, "AMOUNT (INR)", sectionFont, Element.ALIGN_RIGHT);
            addMoneyRow(deductions, "Provident Fund (PF)", record.getProvidentFund(), rowFont, false);
            addMoneyRow(deductions, "Professional Tax", record.getProfessionalTax(), rowFont, true);
            addMoneyRow(deductions, "Income Tax (TDS)", record.getIncomeTax(), rowFont, false);
            addMoneyRow(deductions, "Unpaid Leave Deduction", record.getUnpaidLeaveDeduction(), rowFont, true);
            addMoneyRow(deductions, "Absent Day Deduction", record.getAbsentDeduction(), rowFont, false);
            addMoneyRow(deductions, "Other Deductions", record.getOtherDeductions(), rowFont, true);
            addTotalRow(deductions, "TOTAL DEDUCTIONS", record.getTotalDeductions(), rowBold);

            PdfPCell eWrap = new PdfPCell(earnings);
            eWrap.setPaddingRight(6);
            eWrap.setBorder(Rectangle.NO_BORDER);
            PdfPCell dWrap = new PdfPCell(deductions);
            dWrap.setPaddingLeft(6);
            dWrap.setBorder(Rectangle.NO_BORDER);
            main.addCell(eWrap);
            main.addCell(dWrap);
            doc.add(main);

            doc.add(new Paragraph(" "));

            // Net Salary Highlight Box
            PdfPTable netBox = new PdfPTable(2);
            netBox.setWidthPercentage(100);
            netBox.setWidths(new float[]{65, 35});

            PdfPCell netLeft = new PdfPCell();
            netLeft.setBackgroundColor(GREEN_BG);
            netLeft.setBorderColor(new Color(167, 243, 208));
            netLeft.setPadding(14);
            netLeft.addElement(new Paragraph("NET SALARY PAYABLE (Gross Salary - Total Deductions)",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, GREEN_TEXT)));
            netLeft.addElement(new Paragraph("Amount in words: " + amountInWords(record.getNetSalary()) + " Only",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8.5f, new Color(55, 65, 81))));
            netBox.addCell(netLeft);

            PdfPCell netRight = new PdfPCell(new Paragraph("INR " + money(record.getNetSalary()),
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, GREEN_TEXT)));
            netRight.setBackgroundColor(GREEN_BG);
            netRight.setBorderColor(new Color(167, 243, 208));
            netRight.setPadding(14);
            netRight.setHorizontalAlignment(Element.ALIGN_RIGHT);
            netRight.setVerticalAlignment(Element.ALIGN_MIDDLE);
            netBox.addCell(netRight);
            doc.add(netBox);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph(" "));

            // Formula & Footer
            Paragraph formulaNote = new Paragraph(
                    "Calculation Formula:  Gross Salary = Basic + HRA + Allowances + Bonuses   |   Net Salary = Gross Salary - Total Deductions",
                    FontFactory.getFont(FontFactory.HELVETICA, 7.5f, MUTED));
            formulaNote.setAlignment(Element.ALIGN_CENTER);
            doc.add(formulaNote);

            Paragraph footer = new Paragraph(
                    "This is a computer-generated payslip from " + companyName + " and does not require a physical signature.",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, MUTED));
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(6);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate payslip PDF: " + e.getMessage(), e);
        }
    }

    private void addInfoPair(PdfPTable t, String l1, String v1, String l2, String v2, Font lf, Font vf) {
        addCell(t, l1, lf, SOFT_BG, Element.ALIGN_LEFT, 6);
        addCell(t, v1, vf, Color.WHITE, Element.ALIGN_LEFT, 6);
        addCell(t, l2, lf, SOFT_BG, Element.ALIGN_LEFT, 6);
        addCell(t, v2, vf, Color.WHITE, Element.ALIGN_LEFT, 6);
    }

    private void addStatBox(PdfPTable t, String label, String val, Font lf, Font vf) {
        PdfPCell c = new PdfPCell();
        c.setBackgroundColor(SOFT_BG);
        c.setBorderColor(BORDER);
        c.setPadding(6);
        Paragraph p1 = new Paragraph(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 6.5f, MUTED));
        p1.setAlignment(Element.ALIGN_CENTER);
        Paragraph p2 = new Paragraph(val, vf);
        p2.setAlignment(Element.ALIGN_CENTER);
        c.addElement(p1);
        c.addElement(p2);
        t.addCell(c);
    }

    private void addSectionHeader(PdfPTable t, String text, Font f) {
        addSectionHeader(t, text, f, Element.ALIGN_LEFT);
    }

    private void addSectionHeader(PdfPTable t, String text, Font f, int align) {
        PdfPCell c = new PdfPCell(new Paragraph(text, f));
        c.setBackgroundColor(BRAND_DARK);
        c.setBorderColor(BRAND_DARK);
        c.setPadding(7);
        c.setHorizontalAlignment(align);
        t.addCell(c);
    }

    private void addMoneyRow(PdfPTable t, String label, BigDecimal amount, Font f, boolean shaded) {
        Color bg = shaded ? SOFT_BG : Color.WHITE;
        addCell(t, label, f, bg, Element.ALIGN_LEFT, 6);
        addCell(t, money(amount), f, bg, Element.ALIGN_RIGHT, 6);
    }

    private void addTotalRow(PdfPTable t, String label, BigDecimal amount, Font f) {
        Color bg = new Color(237, 233, 254);
        addCell(t, label, f, bg, Element.ALIGN_LEFT, 7);
        addCell(t, "INR " + money(amount), f, bg, Element.ALIGN_RIGHT, 7);
    }

    private void addCell(PdfPTable t, String text, Font f, Color bg, int align, float pad) {
        PdfPCell c = new PdfPCell(new Paragraph(text, f));
        c.setBackgroundColor(bg);
        c.setBorderColor(BORDER);
        c.setPadding(pad);
        c.setHorizontalAlignment(align);
        t.addCell(c);
    }

    private String money(BigDecimal v) {
        return (v == null ? BigDecimal.ZERO : v).setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String fmt(Double v) {
        if (v == null) return "0";
        return v == Math.floor(v) ? String.valueOf(v.intValue()) : String.format(Locale.US, "%.1f", v);
    }

    private String safe(String v) { return v == null || v.isBlank() ? "-" : v; }

    private static final String[] ONES = {"", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"};
    private static final String[] TENS = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

    private String amountInWords(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) return "Zero Rupees";
        long rupees = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        return convertIndian(rupees).trim() + " Rupees";
    }

    private String convertIndian(long n) {
        if (n < 20) return ONES[(int) n];
        if (n < 100) return TENS[(int) (n / 10)] + (n % 10 != 0 ? " " + ONES[(int) (n % 10)] : "");
        if (n < 1000) return ONES[(int) (n / 100)] + " Hundred" + (n % 100 != 0 ? " " + convertIndian(n % 100) : "");
        if (n < 100_000) return convertIndian(n / 1000) + " Thousand" + (n % 1000 != 0 ? " " + convertIndian(n % 1000) : "");
        if (n < 10_000_000) return convertIndian(n / 100_000) + " Lakh" + (n % 100_000 != 0 ? " " + convertIndian(n % 100_000) : "");
        return convertIndian(n / 10_000_000) + " Crore" + (n % 10_000_000 != 0 ? " " + convertIndian(n % 10_000_000) : "");
    }
}
