package com.hrms.payroll.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.hrms.payroll.entity.Payslip;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.Normalizer;

@Service
public class PayslipPdfService {
    private final JsonMapper jsonMapper;

    public PayslipPdfService(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public byte[] generate(Payslip p) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            JsonNode employee = jsonMapper.readTree(p.getEmployeeSnapshot());
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 18, 50, 780, "HRMS - PAYSLIP");
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 745, "Payslip ID: " + p.getId());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 725, "Period: " + p.getPeriod());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 705, "Employee: " + employee.path("fullName").asText(""));
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 685, "Employee number: " + employee.path("matricule").asText(""));
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 665, "Department: " + employee.path("departmentName").asText(""));
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 625, "Base salary: " + p.getBaseSalary() + " " + p.getCurrency());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 605, "Bonuses: " + p.getBonuses() + " " + p.getCurrency());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 585, "Deductions: " + p.getDeductions() + " " + p.getCurrency());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11, 50, 565, "Absence deductions: " + p.getAbsenceDeductions() + " " + p.getCurrency());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 13, 50, 525, "NET SALARY: " + p.getNetSalary() + " " + p.getCurrency());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10, 50, 485, "Status: " + p.getStatus());
                write(content, new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10, 50, 465, "Generated at: " + p.getGeneratedAt());
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Could not generate payslip PDF", ex);
        }
    }

    private void write(PDPageContentStream content, PDType1Font font, float size,
                       float x, float y, String text) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, y);
        content.showText(toPdfText(text));
        content.endText();
    }

    private String toPdfText(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return normalized.replaceAll("[^\\x20-\\x7E]", "?");
    }
}
