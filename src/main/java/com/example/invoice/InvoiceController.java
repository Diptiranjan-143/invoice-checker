package com.example.invoice;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private static final Set<String> ALLOWED =
            Set.of("application/pdf", "image/png", "image/jpeg", "image/webp", "image/gif");

    private final InvoiceService service;

    public InvoiceController(InvoiceService service) {
        this.service = service;
    }

    @GetMapping
    public List<Invoice> list() {
        return service.all();
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) return error(400, "Please choose a file.");
        if (file.getContentType() == null || !ALLOWED.contains(file.getContentType())) {
            return error(400, "Only PDF, PNG, JPG, WEBP or GIF files are allowed.");
        }
        try {
            return ResponseEntity.ok(service.process(file));
        } catch (Exception e) {
            return error(502, "Could not read the invoice: " + e.getMessage());
        }
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<?> approve(@PathVariable Long id,
                                     @RequestParam(defaultValue = "false") boolean override) {
        try {
            return ResponseEntity.ok(service.setStatus(id, "APPROVED", override));
        } catch (Exception e) {
            return error(400, e.getMessage());
        }
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<?> reject(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(service.setStatus(id, "REJECTED", true));
        } catch (Exception e) {
            return error(400, e.getMessage());
        }
    }

    private ResponseEntity<?> error(int code, String msg) {
        return ResponseEntity.status(code).body(Map.of("error", msg));
    }
}