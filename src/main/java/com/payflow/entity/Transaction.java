package com.payflow.entity;

import com.payflow.enums.TransactionStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Entity representing a Transaction in the PayFlow system.
 */
@Entity
@Table(name = "transactions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_reference", nullable = false, unique = true)
    private String transactionReference;

    @Column(name = "sender_upi_id", nullable = false)
    private String senderUpiId;

    @Column(name = "receiver_upi_id", nullable = false)
    private String receiverUpiId;

    @Column(nullable = false)
    private Double amount;

    @Column(name = "transaction_fee", nullable = false)
    private Double transactionFee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    private String remarks;

    @Column(name = "transaction_time", nullable = false)
    private LocalDateTime transactionTime;

    @PrePersist
    protected void onCreate() {
        if (this.transactionTime == null) {
            this.transactionTime = LocalDateTime.now();
        }
        if (this.transactionFee == null) {
            this.transactionFee = 0.0;
        }
    }
}
