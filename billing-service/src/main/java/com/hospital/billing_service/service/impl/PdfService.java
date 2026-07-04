package com.hospital.billing_service.service.impl;

import com.hospital.billing_service.domain.entity.Invoice;
import com.itextpdf.text.*;
import com.itextpdf.text.pdf.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
public class PdfService {

    @Value("${billing.hospital.name}")
    private String hospitalName;

    @Value("${billing.hospital.address}")
    private String hospitalAddress;

    @Value("${billing.hospital.phone}")
    private String hospitalPhone;

    @Value("${billing.hospital.email}")
    private String hospitalEmail;

    private static final Font TITLE_FONT   = new Font(Font.FontFamily.HELVETICA, 20, Font.BOLD, BaseColor.DARK_GRAY);
    private static final Font HEADER_FONT  = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, BaseColor.WHITE);
    private static final Font LABEL_FONT   = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.DARK_GRAY);
    private static final Font VALUE_FONT   = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL, BaseColor.DARK_GRAY);
    private static final Font TOTAL_FONT   = new Font(Font.FontFamily.HELVETICA, 12, Font.BOLD, new BaseColor(0, 128, 0));
    private static final BaseColor HEADER_BG = new BaseColor(41, 128, 185);
    private static final BaseColor ROW_BG    = new BaseColor(245, 245, 245);

    public byte[] generateInvoicePdf(Invoice invoice) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(doc, out);
            doc.open();

            // Hospital header
            addHospitalHeader(doc);
            doc.add(Chunk.NEWLINE);

            // Invoice title & number
            Paragraph title = new Paragraph("MEDICAL INVOICE", TITLE_FONT);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            Paragraph invNum = new Paragraph(invoice.getInvoiceNumber(), LABEL_FONT);
            invNum.setAlignment(Element.ALIGN_CENTER);
            doc.add(invNum);
            doc.add(Chunk.NEWLINE);

            // Patient & doctor info table
            addInfoSection(doc, invoice);
            doc.add(Chunk.NEWLINE);

            // Charges breakdown table
            addChargesTable(doc, invoice);
            doc.add(Chunk.NEWLINE);

            // Totals
            addTotalsSection(doc, invoice);
            doc.add(Chunk.NEWLINE);

            // Status badge
            addStatusSection(doc, invoice);

            // Footer
            addFooter(doc, invoice);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("PDF generation failed for invoice {}: {}", invoice.getInvoiceNumber(), e.getMessage());
            throw new RuntimeException("Failed to generate invoice PDF: " + e.getMessage());
        }
    }

    private void addHospitalHeader(Document doc) throws DocumentException {
        PdfPTable headerTable = new PdfPTable(1);
        headerTable.setWidthPercentage(100);

        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(HEADER_BG);
        cell.setPadding(15);
        cell.setBorder(Rectangle.NO_BORDER);

        Paragraph name = new Paragraph(hospitalName, new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD, BaseColor.WHITE));
        name.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(name);

        Paragraph addr = new Paragraph(hospitalAddress + "\n" + hospitalPhone + " | " + hospitalEmail,
                new Font(Font.FontFamily.HELVETICA, 9, Font.NORMAL, BaseColor.WHITE));
        addr.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(addr);

        headerTable.addCell(cell);
        doc.add(headerTable);
    }

    private void addInfoSection(Document doc, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1, 1});

        // Patient info
        addInfoCell(table, "PATIENT DETAILS", true, HEADER_BG);
        addInfoCell(table, "INVOICE DETAILS", true, HEADER_BG);

        addInfoCell(table, "Name: " + invoice.getPatientName(), false, BaseColor.WHITE);
        addInfoCell(table, "Invoice #: " + invoice.getInvoiceNumber(), false, BaseColor.WHITE);

        addInfoCell(table, "Email: " + invoice.getPatientEmail(), false, ROW_BG);
        addInfoCell(table, "Date: " + invoice.getCreatedAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy")), false, ROW_BG);

        addInfoCell(table, "Doctor: " + invoice.getDoctorName(), false, BaseColor.WHITE);
        addInfoCell(table, "Appointment: " + invoice.getAppointmentDate(), false, BaseColor.WHITE);

        addInfoCell(table, "Specialty: " + invoice.getDoctorSpecialty(), false, ROW_BG);
        addInfoCell(table, "Status: " + invoice.getStatus().name(), false, ROW_BG);

        doc.add(table);
    }

    private void addChargesTable(Document doc, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{3, 1});

        PdfPCell hDesc = new PdfPCell(new Phrase("Description", HEADER_FONT));
        hDesc.setBackgroundColor(HEADER_BG); hDesc.setPadding(8);
        PdfPCell hAmt = new PdfPCell(new Phrase("Amount (" + invoice.getCurrency() + ")", HEADER_FONT));
        hAmt.setBackgroundColor(HEADER_BG); hAmt.setPadding(8);
        hAmt.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(hDesc);
        table.addCell(hAmt);

        addChargeRow(table, "Consultation Fee - " + invoice.getDoctorSpecialty(), invoice.getConsultationFee(), BaseColor.WHITE);
        if (invoice.getAdditionalCharges() > 0) {
            addChargeRow(table, "Additional Charges", invoice.getAdditionalCharges(), ROW_BG);
        }
        if (invoice.getDiscountAmount() > 0) {
            addChargeRow(table, "Discount Applied", -invoice.getDiscountAmount(), BaseColor.WHITE);
        }
        addChargeRow(table, "VAT (7.5%)", invoice.getVatAmount(), ROW_BG);

        doc.add(table);
    }

    private void addTotalsSection(Document doc, Invoice invoice) throws DocumentException {
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(60);
        table.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.setWidths(new float[]{2, 1});

        addTotalRow(table, "Total Amount:", String.format("%s %.2f", invoice.getCurrency(), invoice.getTotalAmount()), false);
        if (invoice.getInsuranceCoverageAmount() > 0) {
            addTotalRow(table, "Insurance Coverage:", String.format("- %s %.2f", invoice.getCurrency(), invoice.getInsuranceCoverageAmount()), false);
        }
        addTotalRow(table, "AMOUNT DUE:", String.format("%s %.2f", invoice.getCurrency(), invoice.getAmountDue()), true);

        doc.add(table);
    }

    private void addStatusSection(Document doc, Invoice invoice) throws DocumentException {
        String statusMsg = switch (invoice.getStatus()) {
            case PAID -> "✓ PAID IN FULL - Thank you for your payment!";
            case PARTIALLY_PAID -> "⚠ PARTIALLY PAID - Outstanding balance: " + invoice.getCurrency() + " " + String.format("%.2f", invoice.getAmountDue());
            case OVERDUE -> "⚠ OVERDUE - Please make payment immediately";
            case WAIVED -> "✓ WAIVED - No payment required";
            default -> "Payment is due upon receipt";
        };

        Paragraph status = new Paragraph(statusMsg,
                new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD,
                        invoice.getStatus().name().contains("PAID") ? new BaseColor(0, 128, 0) : new BaseColor(200, 50, 0)));
        status.setAlignment(Element.ALIGN_CENTER);
        doc.add(status);
    }

    private void addFooter(Document doc, Invoice invoice) throws DocumentException {
        doc.add(Chunk.NEWLINE);
        Paragraph footer = new Paragraph(
                "Thank you for choosing " + hospitalName + ". For billing inquiries, contact: " + hospitalEmail,
                new Font(Font.FontFamily.HELVETICA, 8, Font.ITALIC, BaseColor.GRAY));
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);
    }

    private void addInfoCell(PdfPTable table, String text, boolean isHeader, BaseColor bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, isHeader ? HEADER_FONT : VALUE_FONT));
        cell.setBackgroundColor(bg);
        cell.setPadding(6);
        if (isHeader) cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        table.addCell(cell);
    }

    private void addChargeRow(PdfPTable table, String desc, double amount, BaseColor bg) {
        PdfPCell d = new PdfPCell(new Phrase(desc, VALUE_FONT));
        d.setBackgroundColor(bg); d.setPadding(6);

        PdfPCell a = new PdfPCell(new Phrase(String.format("%.2f", amount), VALUE_FONT));
        a.setBackgroundColor(bg); a.setPadding(6);
        a.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(d);
        table.addCell(a);
    }

    private void addTotalRow(PdfPTable table, String label, String value, boolean isGrand) {
        Font f = isGrand ? TOTAL_FONT : LABEL_FONT;
        PdfPCell l = new PdfPCell(new Phrase(label, f));
        l.setBorder(isGrand ? Rectangle.TOP : Rectangle.NO_BORDER); l.setPadding(5);

        PdfPCell v = new PdfPCell(new Phrase(value, f));
        v.setBorder(isGrand ? Rectangle.TOP : Rectangle.NO_BORDER);
        v.setPadding(5); v.setHorizontalAlignment(Element.ALIGN_RIGHT);

        table.addCell(l);
        table.addCell(v);
    }
}
