package com.example.invoice;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findAllByOrderByCreatedAtDesc();
    List<Invoice> findByFileHash(String fileHash);
    List<Invoice> findByVendorNameIgnoreCaseAndInvoiceNumberIgnoreCase(String vendorName, String invoiceNumber);
}