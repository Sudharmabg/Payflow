package com.payflow.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletStatementDTO {
    private String upiId;
    private Double currentBalance;
    private Double totalSent;
    private Double totalReceived;
    private Long transactionCount;
}
