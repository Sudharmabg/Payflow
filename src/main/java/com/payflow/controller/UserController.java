package com.payflow.controller;

import com.payflow.dto.request.UserRequestDTO;
import com.payflow.dto.response.UserResponseDTO;
import com.payflow.dto.response.WalletStatementDTO;
import com.payflow.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<Map<String, Object>> registerUser(@Valid @RequestBody UserRequestDTO request) {
        log.info("REST request to register user with UPI: {}", request.getUpiId());
        UserResponseDTO user = userService.registerUser(request);
        return new ResponseEntity<>(Map.<String, Object>of(
                "id", user.getId(),
                "message", "User Registered Successfully"
        ), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        log.info("REST request to fetch all users");
        List<UserResponseDTO> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUserById(@PathVariable Long id) {
        log.info("REST request to fetch user by ID: {}", id);
        UserResponseDTO user = userService.getUserById(id);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/upi/{upiId}")
    public ResponseEntity<UserResponseDTO> getUserByUpiId(@PathVariable String upiId) {
        log.info("REST request to fetch user by UPI ID: {}", upiId);
        UserResponseDTO user = userService.getUserByUpiId(upiId);
        return ResponseEntity.ok(user);
    }

    @GetMapping("/{upiId}/statement")
    public ResponseEntity<WalletStatementDTO> getWalletStatement(@PathVariable String upiId) {
        log.info("REST request to fetch statement for UPI ID: {}", upiId);
        WalletStatementDTO statement = userService.getWalletStatement(upiId);
        return ResponseEntity.ok(statement);
    }
}
