package com.payflow.controller;

import com.payflow.dto.response.TransactionVolumeDTO;
import com.payflow.dto.response.UserResponseDTO;
import com.payflow.service.UserService;
import com.payflow.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/analytics")
@RequiredArgsConstructor
@Slf4j
public class AnalyticsController {

    private final UserService userService;
    private final TransactionService transactionService;

    @GetMapping("/top-users")
    public ResponseEntity<List<UserResponseDTO>> getTopUsers(@RequestParam(defaultValue = "10") int limit) {
        log.info("REST request to fetch top {} users by balance", limit);
        List<UserResponseDTO> topUsers = userService.getTopUsers(limit);
        return ResponseEntity.ok(topUsers);
    }

    @GetMapping("/transaction-volume")
    public ResponseEntity<TransactionVolumeDTO> getTransactionVolume() {
        log.info("REST request to fetch transaction volume stats");
        Double todayVolume = transactionService.getTodayTransactionVolume();
        Double monthVolume = transactionService.getMonthTransactionVolume();
        
        TransactionVolumeDTO response = TransactionVolumeDTO.builder()
                .today(todayVolume)
                .month(monthVolume)
                .build();
                
        return ResponseEntity.ok(response);
    }
}
