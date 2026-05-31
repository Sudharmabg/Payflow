package com.payflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.dto.request.TransactionRequestDTO;
import com.payflow.dto.request.UserRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PayFlowApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextLoads() {
    }

    @Test
    void testUserRegistrationAndLifecycle() throws Exception {
        // 1. Register User 1
        UserRequestDTO user1 = UserRequestDTO.builder()
                .name("Rahul Kumar")
                .upiId("rahul@upi")
                .phoneNumber("9876543210")
                .balance(1000.0)
                .build();

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user1)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message", is("User Registered Successfully")))
                .andExpect(jsonPath("$.id", notNullValue()));

        // 2. Register User 2
        UserRequestDTO user2 = UserRequestDTO.builder()
                .name("Priya Sharma")
                .upiId("priya@upi")
                .phoneNumber("9123456780")
                .balance(500.0)
                .build();

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user2)))
                .andExpect(status().isCreated());

        // 3. Register Duplicate UPI User - should fail with 409
        UserRequestDTO duplicateUpiUser = UserRequestDTO.builder()
                .name("Rahul Duplicate")
                .upiId("rahul@upi")
                .phoneNumber("9876543211")
                .balance(100.0)
                .build();

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(duplicateUpiUser)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", is("UPI already exists")))
                .andExpect(jsonPath("$.status", is(409)));

        // 4. Register with invalid Phone Number - should fail with 400
        UserRequestDTO invalidPhoneUser = UserRequestDTO.builder()
                .name("John")
                .upiId("john@upi")
                .phoneNumber("12345")
                .balance(100.0)
                .build();

        mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidPhoneUser)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Validation failed")))
                .andExpect(jsonPath("$.errors.phoneNumber", is("Phone number must be exactly 10 digits")));

        // 5. Get User by UPI
        mockMvc.perform(get("/users/upi/rahul@upi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("Rahul Kumar")))
                .andExpect(jsonPath("$.balance", is(1000.0)));

        // 6. Perform Send Money Transaction (Successful)
        TransactionRequestDTO transaction = TransactionRequestDTO.builder()
                .senderUpiId("rahul@upi")
                .receiverUpiId("priya@upi")
                .amount(400.0)
                .remarks("Dinner share")
                .build();

        mockMvc.perform(post("/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(transaction)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("SUCCESS")))
                .andExpect(jsonPath("$.amount", is(400.0)))
                .andExpect(jsonPath("$.transactionReference", startsWith("TXN")));

        // 7. Check Sender Wallet Statement
        mockMvc.perform(get("/users/rahul@upi/statement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upiId", is("rahul@upi")))
                .andExpect(jsonPath("$.currentBalance", is(600.0)))
                .andExpect(jsonPath("$.totalSent", is(400.0)))
                .andExpect(jsonPath("$.totalReceived", is(0.0)))
                .andExpect(jsonPath("$.transactionCount", is(1)));

        // 8. Check Receiver Wallet Statement
        mockMvc.perform(get("/users/priya@upi/statement"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentBalance", is(900.0)))
                .andExpect(jsonPath("$.totalReceived", is(400.0)));

        // 9. Send Money (Insufficient Balance) - should fail with 400
        TransactionRequestDTO poorTxn = TransactionRequestDTO.builder()
                .senderUpiId("rahul@upi")
                .receiverUpiId("priya@upi")
                .amount(10000.0)
                .remarks("Buy Car")
                .build();

        mockMvc.perform(post("/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(poorTxn)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Insufficient balance")))
                .andExpect(jsonPath("$.status", is(400)));

        // 10. Check Analytics APIs
        mockMvc.perform(get("/analytics/top-users?limit=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].upiId", is("priya@upi")))
                .andExpect(jsonPath("$[0].balance", is(900.0)))
                .andExpect(jsonPath("$[1].upiId", is("rahul@upi")))
                .andExpect(jsonPath("$[1].balance", is(600.0)));

        mockMvc.perform(get("/analytics/transaction-volume"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today", is(400.0)))
                .andExpect(jsonPath("$.month", is(400.0)));
    }
}
