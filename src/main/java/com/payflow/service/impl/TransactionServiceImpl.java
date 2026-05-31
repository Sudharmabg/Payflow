package com.payflow.service.impl;

import com.payflow.dto.request.TransactionRequestDTO;
import com.payflow.dto.response.TransactionResponseDTO;
import com.payflow.entity.Transaction;
import com.payflow.entity.User;
import com.payflow.enums.TransactionStatus;
import com.payflow.exception.InsufficientBalanceException;
import com.payflow.exception.UserNotFoundException;
import com.payflow.repository.UserRepository;
import com.payflow.repository.TransactionRepository;
import com.payflow.service.TransactionService;
import com.payflow.util.TransactionRefGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionServiceImpl implements TransactionService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionRefGenerator refGenerator;

    @Override
    @Transactional
    public TransactionResponseDTO sendMoney(TransactionRequestDTO request) {
        String senderUpi = request.getSenderUpiId();
        String receiverUpi = request.getReceiverUpiId();
        Double amount = request.getAmount();

        log.info("Initiating transfer of INR {} from {} to {}", amount, senderUpi, receiverUpi);

        if (senderUpi.equalsIgnoreCase(receiverUpi)) {
            log.error("Transfer failed. Sender and Receiver UPI IDs are identical: {}", senderUpi);
            throw new IllegalArgumentException("Sender and receiver cannot be the same user");
        }

        if (amount <= 0) {
            log.error("Transfer failed. Invalid amount requested: {}", amount);
            throw new IllegalArgumentException("Amount must be greater than zero");
        }

        // To prevent deadlocks when A transfers to B, and B transfers to A concurrently,
        // lock user rows in lexicographical order.
        User sender;
        User receiver;

        if (senderUpi.compareToIgnoreCase(receiverUpi) < 0) {
            sender = userRepository.findByUpiIdWithLock(senderUpi)
                    .orElseThrow(() -> new UserNotFoundException("User not found"));
            receiver = userRepository.findByUpiIdWithLock(receiverUpi)
                    .orElseThrow(() -> new UserNotFoundException("User not found"));
        } else {
            receiver = userRepository.findByUpiIdWithLock(receiverUpi)
                    .orElseThrow(() -> new UserNotFoundException("User not found"));
            sender = userRepository.findByUpiIdWithLock(senderUpi)
                    .orElseThrow(() -> new UserNotFoundException("User not found"));
        }

        // Generate custom transaction reference
        String txnRef = refGenerator.generateReference();

        // Check sender balance
        if (sender.getBalance() < amount) {
            log.error("Transfer failed. Sender {} has insufficient balance. Current: {}, Requested: {}",
                    senderUpi, sender.getBalance(), amount);
            
            // Persist failed transaction record
            Transaction failedTxn = Transaction.builder()
                    .transactionReference(txnRef)
                    .senderUpiId(senderUpi)
                    .receiverUpiId(receiverUpi)
                    .amount(amount)
                    .transactionFee(0.0)
                    .status(TransactionStatus.FAILED)
                    .remarks(request.getRemarks())
                    .transactionTime(LocalDateTime.now())
                    .build();
            transactionRepository.save(failedTxn);

            throw new InsufficientBalanceException("Insufficient balance");
        }

        // Deduct and credit
        sender.setBalance(sender.getBalance() - amount);
        receiver.setBalance(receiver.getBalance() + amount);

        // Save updated users
        userRepository.save(sender);
        userRepository.save(receiver);

        // Save success transaction
        Transaction successTxn = Transaction.builder()
                .transactionReference(txnRef)
                .senderUpiId(senderUpi)
                .receiverUpiId(receiverUpi)
                .amount(amount)
                .transactionFee(0.0)
                .status(TransactionStatus.SUCCESS)
                .remarks(request.getRemarks())
                .transactionTime(LocalDateTime.now())
                .build();
        
        transactionRepository.save(successTxn);
        log.info("Transfer completed successfully. Reference ID: {}", txnRef);

        return TransactionResponseDTO.builder()
                .transactionReference(txnRef)
                .amount(amount)
                .status(TransactionStatus.SUCCESS)
                .message("Transaction Successful")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransactionResponseDTO> getTransactionHistory(String upiId) {
        log.debug("Fetching transaction history for UPI: {}", upiId);
        
        // Throw UserNotFoundException if user doesn't exist
        if (!userRepository.existsByUpiId(upiId)) {
            throw new UserNotFoundException("User not found");
        }

        List<Transaction> txns = transactionRepository
                .findBySenderUpiIdOrReceiverUpiIdOrderByTransactionTimeDesc(upiId, upiId);

        return txns.stream()
                .map(t -> TransactionResponseDTO.builder()
                        .transactionReference(t.getTransactionReference())
                        .amount(t.getAmount())
                        .status(t.getStatus())
                        .message(t.getRemarks()) // Let's populate the remark or status message
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Double getTodayTransactionVolume() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        return transactionRepository.sumTransactionVolumeSince(startOfDay);
    }

    @Override
    @Transactional(readOnly = true)
    public Double getMonthTransactionVolume() {
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        return transactionRepository.sumTransactionVolumeSince(startOfMonth);
    }
}
