package com.payflow.dto.response;

import com.payflow.enums.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponseDTO {
    private String transactionReference;
    private Double amount;
    private TransactionStatus status;
    private String message;
}
