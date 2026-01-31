package com.recargapay.walletservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.recargapay.walletservice.dto.*;
import com.recargapay.walletservice.repository.TransactionRepository;
import com.recargapay.walletservice.repository.WalletRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the Wallet Service API.
 * 
 * These tests verify the complete request/response cycle through all layers
 * of the application, using an in-memory H2 database. They validate that
 * the API endpoints work correctly and return the expected responses.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WalletIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    private static final String BASE_URL = "/api/v1";

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Nested
    @DisplayName("Wallet Creation Tests")
    class WalletCreationTests {

        @Test
        @DisplayName("Should create wallet successfully")
        void shouldCreateWalletSuccessfully() throws Exception {
            CreateWalletRequest request = new CreateWalletRequest("user-001");

            mockMvc.perform(post(BASE_URL + "/wallets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.userId").value("user-001"))
                    .andExpect(jsonPath("$.balance").value(0))
                    .andExpect(jsonPath("$.createdAt").exists());
        }

        @Test
        @DisplayName("Should return 409 Conflict for duplicate wallet")
        void shouldReturnConflictForDuplicateWallet() throws Exception {
            CreateWalletRequest request = new CreateWalletRequest("user-002");

            // Create first wallet
            mockMvc.perform(post(BASE_URL + "/wallets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            // Attempt to create duplicate
            mockMvc.perform(post(BASE_URL + "/wallets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("DUPLICATE_WALLET"));
        }

        @Test
        @DisplayName("Should return 400 Bad Request for missing userId")
        void shouldReturnBadRequestForMissingUserId() throws Exception {
            mockMvc.perform(post(BASE_URL + "/wallets")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("Deposit Tests")
    class DepositTests {

        @Test
        @DisplayName("Should deposit funds successfully")
        void shouldDepositSuccessfully() throws Exception {
            // Create wallet first
            UUID walletId = createWallet("deposit-user-001");

            DepositRequest depositRequest = new DepositRequest(new BigDecimal("100.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(depositRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value("DEPOSIT"))
                    .andExpect(jsonPath("$.amount").value(100.00))
                    .andExpect(jsonPath("$.balanceAfter").value(100.00));
        }

        @Test
        @DisplayName("Should accumulate balance with multiple deposits")
        void shouldAccumulateBalanceWithMultipleDeposits() throws Exception {
            UUID walletId = createWallet("deposit-user-002");

            // First deposit
            DepositRequest deposit1 = new DepositRequest(new BigDecimal("50.00"));
            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(deposit1)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balanceAfter").value(50.00));

            // Second deposit
            DepositRequest deposit2 = new DepositRequest(new BigDecimal("75.50"));
            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(deposit2)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balanceAfter").value(125.50));
        }

        @Test
        @DisplayName("Should return 404 for non-existent wallet")
        void shouldReturn404ForNonExistentWallet() throws Exception {
            UUID nonExistentId = UUID.randomUUID();
            DepositRequest request = new DepositRequest(new BigDecimal("100.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + nonExistentId + "/deposits")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("WALLET_NOT_FOUND"));
        }

        @Test
        @DisplayName("Should return 400 for invalid amount")
        void shouldReturn400ForInvalidAmount() throws Exception {
            UUID walletId = createWallet("deposit-user-003");
            DepositRequest request = new DepositRequest(new BigDecimal("-10.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("Withdrawal Tests")
    class WithdrawalTests {

        @Test
        @DisplayName("Should withdraw funds successfully")
        void shouldWithdrawSuccessfully() throws Exception {
            UUID walletId = createWallet("withdraw-user-001");
            depositFunds(walletId, new BigDecimal("100.00"));

            WithdrawRequest withdrawRequest = new WithdrawRequest(new BigDecimal("30.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(withdrawRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.type").value("WITHDRAWAL"))
                    .andExpect(jsonPath("$.amount").value(-30.00))
                    .andExpect(jsonPath("$.balanceAfter").value(70.00));
        }

        @Test
        @DisplayName("Should return 422 for insufficient funds")
        void shouldReturn422ForInsufficientFunds() throws Exception {
            UUID walletId = createWallet("withdraw-user-002");
            depositFunds(walletId, new BigDecimal("50.00"));

            WithdrawRequest withdrawRequest = new WithdrawRequest(new BigDecimal("100.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(withdrawRequest)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"))
                    .andExpect(jsonPath("$.requestedAmount").value(100.00))
                    .andExpect(jsonPath("$.availableBalance").value(50.00));
        }

        @Test
        @DisplayName("Should allow withdrawal of exact balance")
        void shouldAllowWithdrawalOfExactBalance() throws Exception {
            UUID walletId = createWallet("withdraw-user-003");
            depositFunds(walletId, new BigDecimal("100.00"));

            WithdrawRequest withdrawRequest = new WithdrawRequest(new BigDecimal("100.00"));

            mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(withdrawRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balanceAfter").value(0));
        }
    }

    @Nested
    @DisplayName("Transfer Tests")
    class TransferTests {

        @Test
        @DisplayName("Should transfer funds successfully between wallets")
        void shouldTransferSuccessfully() throws Exception {
            UUID fromWalletId = createWallet("transfer-from-001");
            UUID toWalletId = createWallet("transfer-to-001");
            depositFunds(fromWalletId, new BigDecimal("100.00"));

            TransferRequest transferRequest = new TransferRequest(
                    fromWalletId, toWalletId, new BigDecimal("40.00"));

            mockMvc.perform(post(BASE_URL + "/transfers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(transferRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.fromWalletId").value(fromWalletId.toString()))
                    .andExpect(jsonPath("$.toWalletId").value(toWalletId.toString()))
                    .andExpect(jsonPath("$.amount").value(40.00))
                    .andExpect(jsonPath("$.fromWalletBalanceAfter").value(60.00))
                    .andExpect(jsonPath("$.toWalletBalanceAfter").value(40.00));

            // Verify balances
            verifyBalance(fromWalletId, new BigDecimal("60.00"));
            verifyBalance(toWalletId, new BigDecimal("40.00"));
        }

        @Test
        @DisplayName("Should return 400 for transfer to same wallet")
        void shouldReturn400ForSameWalletTransfer() throws Exception {
            UUID walletId = createWallet("transfer-same-001");
            depositFunds(walletId, new BigDecimal("100.00"));

            TransferRequest transferRequest = new TransferRequest(
                    walletId, walletId, new BigDecimal("40.00"));

            mockMvc.perform(post(BASE_URL + "/transfers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(transferRequest)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("SAME_WALLET_TRANSFER"));
        }

        @Test
        @DisplayName("Should return 422 for transfer with insufficient funds")
        void shouldReturn422ForTransferWithInsufficientFunds() throws Exception {
            UUID fromWalletId = createWallet("transfer-from-002");
            UUID toWalletId = createWallet("transfer-to-002");
            depositFunds(fromWalletId, new BigDecimal("50.00"));

            TransferRequest transferRequest = new TransferRequest(
                    fromWalletId, toWalletId, new BigDecimal("100.00"));

            mockMvc.perform(post(BASE_URL + "/transfers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(transferRequest)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));
        }
    }

    @Nested
    @DisplayName("Balance Query Tests")
    class BalanceQueryTests {

        @Test
        @DisplayName("Should return current balance")
        void shouldReturnCurrentBalance() throws Exception {
            UUID walletId = createWallet("balance-user-001");
            depositFunds(walletId, new BigDecimal("150.00"));

            mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/balance"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.walletId").value(walletId.toString()))
                    .andExpect(jsonPath("$.balance").value(150.00))
                    .andExpect(jsonPath("$.historical").value(false));
        }

        @Test
        @DisplayName("Should return historical balance at specific timestamp")
        void shouldReturnHistoricalBalance() throws Exception {
            UUID walletId = createWallet("balance-user-002");
            
            // Make a deposit
            depositFunds(walletId, new BigDecimal("100.00"));
            
            // Record timestamp after first deposit
            Thread.sleep(100); // Ensure timestamp difference
            Instant afterFirstDeposit = Instant.now();
            Thread.sleep(100);
            
            // Make another deposit
            depositFunds(walletId, new BigDecimal("50.00"));

            // Query historical balance (should be 100.00)
            mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/balance")
                            .param("at", afterFirstDeposit.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(100.00))
                    .andExpect(jsonPath("$.historical").value(true));

            // Query current balance (should be 150.00)
            mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/balance"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.balance").value(150.00));
        }
    }

    @Nested
    @DisplayName("Transaction History Tests")
    class TransactionHistoryTests {

        @Test
        @DisplayName("Should return transaction history")
        void shouldReturnTransactionHistory() throws Exception {
            UUID walletId = createWallet("history-user-001");
            depositFunds(walletId, new BigDecimal("100.00"));
            withdrawFunds(walletId, new BigDecimal("30.00"));

            mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/transactions"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                    .andExpect(jsonPath("$[1].type").value("DEPOSIT"));
        }
    }

    @Nested
    @DisplayName("Health Check Tests")
    class HealthCheckTests {

        @Test
        @DisplayName("Should return health status")
        void shouldReturnHealthStatus() throws Exception {
            mockMvc.perform(get(BASE_URL + "/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.service").value("wallet-service"));
        }

        @Test
        @DisplayName("Should return ready status")
        void shouldReturnReadyStatus() throws Exception {
            mockMvc.perform(get(BASE_URL + "/ready"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("READY"));
        }
    }

    // Helper methods

    private UUID createWallet(String userId) throws Exception {
        CreateWalletRequest request = new CreateWalletRequest(userId);
        MvcResult result = mockMvc.perform(post(BASE_URL + "/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        WalletResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), WalletResponse.class);
        return response.getId();
    }

    private void depositFunds(UUID walletId, BigDecimal amount) throws Exception {
        DepositRequest request = new DepositRequest(amount);
        mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    private void withdrawFunds(UUID walletId, BigDecimal amount) throws Exception {
        WithdrawRequest request = new WithdrawRequest(amount);
        mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    private void verifyBalance(UUID walletId, BigDecimal expectedBalance) throws Exception {
        mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/balance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(expectedBalance.doubleValue()));
    }
}
