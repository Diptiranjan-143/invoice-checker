package com.example.invoice;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Public fields keep this beginner-friendly (no getters/setters needed).
@Entity
public class Invoice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String fileName;
    public String fileHash;          // fingerprint of the file, used to catch re-uploads

    public String vendorName;
    public String invoiceNumber;
    public LocalDate invoiceDate;
    public LocalDate dueDate;
    public String currency;
    public BigDecimal subtotal;
    public BigDecimal tax;
    public BigDecimal total;

    public String status;            // READY, NEEDS_REVIEW, APPROVED, REJECTED
    public String confidence;        // high / medium / low (AI's own opinion)

    @Column(length = 3000)
    public String issues;            // one problem per line

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "invoice_id")
    public List<LineItem> lineItems = new ArrayList<>();

    public LocalDateTime createdAt = LocalDateTime.now();
}