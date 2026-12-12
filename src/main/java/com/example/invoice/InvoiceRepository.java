package com.example.invoice;

import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findAllByOrderByCreatedAtDesc();
    List<Invoice> findByFileHash(String fileHash);
    List<Invoice> findByVendorNameIgnoreCaseAndInvoiceNumberIgnoreCase(String vendorName, String invoiceNumber);

    // NEW: same vendor + same invoice date + same total (used to find "similar" invoices)
    List<Invoice> findByVendorNameIgnoreCaseAndInvoiceDateAndTotal(String vendorName, LocalDate invoiceDate, BigDecimal total);
}