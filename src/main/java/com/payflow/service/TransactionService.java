package com.payflow.service;

import com.payflow.dto.request.TransactionRequestDTO;
import com.payflow.dto.response.TransactionResponseDTO;
import java.util.List;

public interface TransactionService {

    /**
     * Executes a funds transfer between two registered users.
     *
     * @param transactionRequestDTO Details of the transfer request.
     * @return Result of the transaction.
     */
    TransactionResponseDTO sendMoney(TransactionRequestDTO transactionRequestDTO);

    /**
     * Retrieves the history of all transactions (sent or received) for a given UPI ID.
     *
     * @param upiId UPI ID of the user.
     * @return List of transaction details.
     */
    List<TransactionResponseDTO> getTransactionHistory(String upiId);

    /**
     * Computes the cumulative value of successful transactions completed today.
     *
     * @return Double transaction volume.
     */
    Double getTodayTransactionVolume();

    /**
     * Computes the cumulative value of successful transactions completed during the current month.
     *
     * @return Double transaction volume.
     */
    Double getMonthTransactionVolume();
}
