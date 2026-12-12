package com.example.invoice;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
public class InvoiceService {

    private static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private final InvoiceRepository repo;
    private final AiExtractionService ai;

    public InvoiceService(InvoiceRepository repo, AiExtractionService ai) {
        this.repo = repo;
        this.ai = ai;
    }

    public List<Invoice> all() {
        return repo.findAllByOrderByCreatedAtDesc();
    }

    public Invoice process(MultipartFile file) throws Exception {
        byte[] bytes = file.getBytes();
        JsonNode j = ai.extract(bytes, file.getContentType());

        Invoice inv = new Invoice();
        inv.fileName = file.getOriginalFilename();
        inv.fileHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        inv.vendorName = text(j, "vendor_name");
        inv.invoiceNumber = text(j, "invoice_number");
        inv.invoiceDate = date(j, "invoice_date");
        inv.dueDate = date(j, "due_date");
        inv.currency = text(j, "currency");
        inv.subtotal = number(j, "subtotal");
        inv.tax = number(j, "tax");
        inv.total = number(j, "total");
        inv.confidence = text(j, "confidence") == null ? "low" : text(j, "confidence");

        for (JsonNode n : j.path("line_items")) {
            LineItem li = new LineItem();
            li.description = text(n, "description");
            li.quantity = number(n, "quantity");
            li.unitPrice = number(n, "unit_price");
            li.amount = number(n, "amount");
            inv.lineItems.add(li);
        }

        List<String> issues = validate(inv, text(j, "notes"));
        inv.issues = String.join("\n", issues);
        inv.status = issues.isEmpty() ? "READY" : "NEEDS_REVIEW";
        return repo.save(inv);
    }

    public Invoice setStatus(Long id, String newStatus, boolean override) {
        Invoice inv = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (newStatus.equals("APPROVED") && "NEEDS_REVIEW".equals(inv.status) && !override) {
            throw new IllegalStateException("This invoice needs review. Please confirm to approve anyway.");
        }
        inv.status = newStatus;
        return repo.save(inv);
    }

    // ---------- Our own checks. We do NOT trust the AI blindly. ----------
    private List<String> validate(Invoice inv, String aiNotes) {
        List<String> issues = new ArrayList<>();

        // 1. Duplicates (the "paid twice" problem) go first
        if (!repo.findByFileHash(inv.fileHash).isEmpty()) {
            issues.add("DUPLICATE: this exact file was already uploaded.");
        }
        if (inv.vendorName != null && inv.invoiceNumber != null
                && !repo.findByVendorNameIgnoreCaseAndInvoiceNumberIgnoreCase(inv.vendorName, inv.invoiceNumber).isEmpty()) {
            issues.add("POSSIBLE DUPLICATE: an invoice with the same vendor and invoice number already exists.");
        }

        // 1b. NEW: similar invoice = same vendor + same invoice date + same total, but a DIFFERENT invoice number
        if (inv.vendorName != null && inv.invoiceDate != null && inv.total != null) {
            for (Invoice other : repo.findByVendorNameIgnoreCaseAndInvoiceDateAndTotal(
                    inv.vendorName, inv.invoiceDate, inv.total)) {
                boolean sameNumber = inv.invoiceNumber != null && inv.invoiceNumber.equalsIgnoreCase(other.invoiceNumber);
                if (!sameNumber) {   // same number is already reported by the check above
                    issues.add("SIMILAR INVOICE: same vendor, invoice date and total as invoice #"
                            + other.invoiceNumber + " (the invoice number is different). Check that it is not a double bill.");
                    break;           // one warning is enough
                }
            }
        }

        // 2. Missing fields
        if (inv.vendorName == null) issues.add("Vendor name is missing.");
        if (inv.invoiceNumber == null) issues.add("Invoice number is missing.");
        if (inv.invoiceDate == null) issues.add("Invoice date is missing or unreadable.");
        if (inv.total == null) issues.add("Total is missing.");
        if (inv.lineItems.isEmpty()) issues.add("No line items were found.");

        // 3. Date sense
        if (inv.invoiceDate != null && inv.invoiceDate.isAfter(LocalDate.now())) {
            issues.add("Invoice date is in the future.");
        }
        if (inv.invoiceDate != null && inv.dueDate != null && inv.dueDate.isBefore(inv.invoiceDate)) {
            issues.add("Due date is before the invoice date.");
        }

        // 4. Maths
        if (inv.total != null && inv.total.signum() <= 0) issues.add("Total is zero or negative.");

        BigDecimal sum = BigDecimal.ZERO;
        int row = 1;
        for (LineItem li : inv.lineItems) {
            if (li.amount == null) {
                issues.add("Line " + row + ": amount is missing.");
            } else {
                sum = sum.add(li.amount);
                if (li.quantity != null && li.unitPrice != null
                        && differs(li.quantity.multiply(li.unitPrice), li.amount)) {
                    issues.add("Line " + row + ": quantity × unit price does not equal the amount.");
                }
            }
            row++;
        }
        if (inv.subtotal != null && !inv.lineItems.isEmpty() && differs(sum, inv.subtotal)) {
            issues.add("Line items add up to " + sum + " but subtotal says " + inv.subtotal + ".");
        }
        if (inv.subtotal != null && inv.total != null) {
            BigDecimal tax = inv.tax == null ? BigDecimal.ZERO : inv.tax;
            if (differs(inv.subtotal.add(tax), inv.total)) {
                issues.add("Subtotal + tax does not equal the total.");
            }
        } else if (inv.subtotal == null && inv.total != null && !inv.lineItems.isEmpty()
                && inv.tax == null && differs(sum, inv.total)) {
            issues.add("Line items add up to " + sum + " but total says " + inv.total + ".");
        }

        // 5. The AI's own doubts
        if (!"high".equalsIgnoreCase(inv.confidence)) {
            issues.add("The AI is not fully confident (" + inv.confidence + ").");
        }
        if (aiNotes != null) {
            issues.add("AI note: " + (aiNotes.length() > 400 ? aiNotes.substring(0, 400) : aiNotes));
        }
        return issues;
    }

    // ---------- small helpers ----------
    private boolean differs(BigDecimal a, BigDecimal b) {
        return a.subtract(b).abs().compareTo(TOLERANCE) > 0;
    }

    private String text(JsonNode j, String key) {
        JsonNode n = j.path(key);
        if (n.isMissingNode() || n.isNull() || !n.isValueNode()) return null;
        String s = n.asString().trim();
        return s.isEmpty() ? null : s;
    }

    private BigDecimal number(JsonNode j, String key) {
        JsonNode n = j.path(key);
        if (n.isMissingNode() || n.isNull() || !n.isValueNode()) return null;
        if (n.isNumber()) return n.decimalValue();
        try {
            return new BigDecimal(n.asString().replaceAll("[^0-9.\\-]", ""));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDate date(JsonNode j, String key) {
        String s = text(j, key);
        if (s == null) return null;
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            return null;
        }
    }
}