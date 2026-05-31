package com.payflow.controller;

import com.payflow.dto.request.TransactionRequestDTO;
import com.payflow.dto.response.TransactionResponseDTO;
import com.payflow.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/transactions")
@RequiredArgsConstructor
@Slf4j
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping
    public ResponseEntity<TransactionResponseDTO> sendMoney(@Valid @RequestBody TransactionRequestDTO request) {
        log.info("REST request to process transaction between: {} and {}", request.getSenderUpiId(), request.getReceiverUpiId());
        TransactionResponseDTO response = transactionService.sendMoney(request);
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping("/user/{upiId}")
    public ResponseEntity<List<Map<String, Object>>> getTransactionHistory(@PathVariable String upiId) {
        log.info("REST request to fetch transaction history for user: {}", upiId);
        List<TransactionResponseDTO> history = transactionService.getTransactionHistory(upiId);
        List<Map<String, Object>> filteredHistory = history.stream()
                .map(t -> Map.<String, Object>of(
                        "transactionReference", t.getTransactionReference(),
                        "amount", t.getAmount()
                ))
                .collect(Collectors.toList());
        return ResponseEntity.ok(filteredHistory);
    }
}
