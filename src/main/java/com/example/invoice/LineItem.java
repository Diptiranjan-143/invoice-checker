package com.example.invoice;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class LineItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(length = 500)
    public String description;
    public BigDecimal quantity;
    public BigDecimal unitPrice;
    public BigDecimal amount;
}