package com.hrms.payroll.controller;

import com.hrms.payroll.dto.ApiDtos.PayslipResponse;
import com.hrms.payroll.entity.Payslip;
import com.hrms.payroll.service.PayslipPdfService;
import com.hrms.payroll.service.PayslipService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/payslips")
public class PayslipController {
    private final PayslipService payslipService;
    private final PayslipPdfService pdfService;

    public PayslipController(PayslipService payslipService, PayslipPdfService pdfService) {
        this.payslipService = payslipService;
        this.pdfService = pdfService;
    }

    @GetMapping("/me")
    public List<PayslipResponse> mine() { return payslipService.getMine(); }

    @GetMapping("/{id}")
    public PayslipResponse get(@PathVariable Long id) { return payslipService.getAccessible(id); }

    @GetMapping("/{id}/download")
    public ResponseEntity<ByteArrayResource> download(@PathVariable Long id) {
        Payslip payslip = payslipService.getEntityAccessible(id);
        byte[] pdf = pdfService.generate(payslip);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("payslip-" + id + ".pdf", StandardCharsets.UTF_8).build().toString())
                .contentLength(pdf.length)
                .body(new ByteArrayResource(pdf));
    }
}
