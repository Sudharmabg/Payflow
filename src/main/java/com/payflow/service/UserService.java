package com.payflow.service;

import com.payflow.dto.request.UserRequestDTO;
import com.payflow.dto.response.UserResponseDTO;
import com.payflow.dto.response.WalletStatementDTO;
import java.util.List;

public interface UserService {

    /**
     * Registers a new user in the system.
     *
     * @param userRequestDTO Details of the user to be registered.
     * @return Registered user details.
     */
    UserResponseDTO registerUser(UserRequestDTO userRequestDTO);

    /**
     * Retrieves a user by their ID.
     *
     * @param id The primary key of the user.
     * @return User details.
     */
    UserResponseDTO getUserById(Long id);

    /**
     * Retrieves a user by their UPI ID.
     *
     * @param upiId The UPI ID of the user.
     * @return User details.
     */
    UserResponseDTO getUserByUpiId(String upiId);

    /**
     * Retrieves all users registered in the system.
     *
     * @return List of all users.
     */
    List<UserResponseDTO> getAllUsers();

    /**
     * Generates a transaction summary wallet statement for a user.
     *
     * @param upiId UPI ID of the user.
     * @return Wallet statement details.
     */
    WalletStatementDTO getWalletStatement(String upiId);

    /**
     * Retrieves the top users with the highest wallet balances.
     *
     * @param limit Maximum number of users to retrieve.
     * @return List of top users.
     */
    List<UserResponseDTO> getTopUsers(int limit);
}
