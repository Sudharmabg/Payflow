package com.payflow.service.impl;

import com.payflow.dto.request.UserRequestDTO;
import com.payflow.dto.response.UserResponseDTO;
import com.payflow.dto.response.WalletStatementDTO;
import com.payflow.entity.User;
import com.payflow.exception.DuplicateUserException;
import com.payflow.exception.UserNotFoundException;
import com.payflow.repository.UserRepository;
import com.payflow.repository.TransactionRepository;
import com.payflow.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional
    public UserResponseDTO registerUser(UserRequestDTO userRequestDTO) {
        log.info("Attempting to register user with UPI ID: {}", userRequestDTO.getUpiId());

        if (userRepository.existsByUpiId(userRequestDTO.getUpiId())) {
            log.error("Registration failed. UPI ID {} is already registered", userRequestDTO.getUpiId());
            throw new DuplicateUserException("UPI already exists");
        }

        if (userRepository.existsByPhoneNumber(userRequestDTO.getPhoneNumber())) {
            log.error("Registration failed. Phone number {} is already registered", userRequestDTO.getPhoneNumber());
            throw new DuplicateUserException("Phone number already exists");
        }

        User user = User.builder()
                .name(userRequestDTO.getName())
                .upiId(userRequestDTO.getUpiId())
                .phoneNumber(userRequestDTO.getPhoneNumber())
                .balance(userRequestDTO.getBalance())
                .active(true)
                .build();

        User savedUser = userRepository.save(user);
        log.info("User registered successfully. Assigned ID: {}", savedUser.getId());

        return mapToResponseDTO(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDTO getUserById(Long id) {
        log.debug("Fetching user by ID: {}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        return mapToResponseDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponseDTO getUserByUpiId(String upiId) {
        log.debug("Fetching user by UPI ID: {}", upiId);
        User user = userRepository.findByUpiId(upiId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        return mapToResponseDTO(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDTO> getAllUsers() {
        log.debug("Fetching all registered users");
        return userRepository.findAll().stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public WalletStatementDTO getWalletStatement(String upiId) {
        log.info("Generating wallet statement for UPI: {}", upiId);
        User user = userRepository.findByUpiId(upiId)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Double totalSent = transactionRepository.sumAmountBySenderUpiIdAndStatusSuccess(upiId);
        Double totalReceived = transactionRepository.sumAmountByReceiverUpiIdAndStatusSuccess(upiId);
        Long txnCount = transactionRepository.countAllTransactionsByUpiId(upiId);

        return WalletStatementDTO.builder()
                .upiId(upiId)
                .currentBalance(user.getBalance())
                .totalSent(totalSent)
                .totalReceived(totalReceived)
                .transactionCount(txnCount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponseDTO> getTopUsers(int limit) {
        log.debug("Fetching top {} users by balance", limit);
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "balance"));
        return userRepository.findAll(pageable).getContent().stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    private UserResponseDTO mapToResponseDTO(User user) {
        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .upiId(user.getUpiId())
                .phoneNumber(user.getPhoneNumber())
                .balance(user.getBalance())
                .active(user.getActive())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
