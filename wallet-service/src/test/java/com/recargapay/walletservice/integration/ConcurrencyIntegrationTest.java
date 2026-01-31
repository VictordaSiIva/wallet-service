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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Concurrency tests for the Wallet Service.
 * 
 * These tests verify that the service handles concurrent operations correctly,
 * ensuring data consistency and preventing race conditions. They simulate
 * real-world scenarios where multiple users might interact with the same
 * wallet simultaneously.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ConcurrencyIntegrationTest {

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

    @Test
    @DisplayName("Should handle concurrent deposits correctly")
    void shouldHandleConcurrentDepositsCorrectly() throws Exception {
        // Create wallet
        UUID walletId = createWallet("concurrent-deposit-user");

        int numberOfThreads = 10;
        BigDecimal depositAmount = new BigDecimal("10.00");
        BigDecimal expectedFinalBalance = depositAmount.multiply(BigDecimal.valueOf(numberOfThreads));

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < numberOfThreads; i++) {
            futures.add(executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await(); // Wait for all threads to be ready

                    DepositRequest request = new DepositRequest(depositAmount);
                    mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(request)))
                            .andExpect(status().isOk());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                }
            }));
        }

        // Wait for all tasks to complete
        executor.shutdown();
        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        // Verify results
        assertEquals(numberOfThreads, successCount.get(), "All deposits should succeed");
        assertEquals(0, failureCount.get(), "No deposits should fail");

        // Verify final balance
        verifyBalance(walletId, expectedFinalBalance);
    }

    @Test
    @DisplayName("Should prevent overdraft with concurrent withdrawals")
    void shouldPreventOverdraftWithConcurrentWithdrawals() throws Exception {
        // Create wallet with initial balance
        UUID walletId = createWallet("concurrent-withdraw-user");
        depositFunds(walletId, new BigDecimal("100.00"));

        int numberOfThreads = 10;
        BigDecimal withdrawAmount = new BigDecimal("20.00"); // Total would be 200, but only 100 available

        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger insufficientFundsCount = new AtomicInteger(0);

        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await();

                    WithdrawRequest request = new WithdrawRequest(withdrawAmount);
                    MvcResult result = mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(request)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 200) {
                        successCount.incrementAndGet();
                    } else if (result.getResponse().getStatus() == 422) {
                        insufficientFundsCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Ignore
                }
            });
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(30, TimeUnit.SECONDS));

        // Exactly 5 withdrawals should succeed (100 / 20 = 5)
        assertEquals(5, successCount.get(), "Exactly 5 withdrawals should succeed");
        assertEquals(5, insufficientFundsCount.get(), "5 withdrawals should fail due to insufficient funds");

        // Final balance should be 0
        verifyBalance(walletId, BigDecimal.ZERO);
    }

    @Test
    @DisplayName("Should handle concurrent transfers between wallets correctly")
    void shouldHandleConcurrentTransfersCorrectly() throws Exception {
        // Create two wallets
        UUID wallet1 = createWallet("transfer-user-1");
        UUID wallet2 = createWallet("transfer-user-2");

        // Initial balances
        depositFunds(wallet1, new BigDecimal("500.00"));
        depositFunds(wallet2, new BigDecimal("500.00"));

        int numberOfTransfers = 20;
        BigDecimal transferAmount = new BigDecimal("10.00");

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch latch = new CountDownLatch(numberOfTransfers);
        AtomicInteger successCount = new AtomicInteger(0);

        // Half transfers from wallet1 to wallet2, half from wallet2 to wallet1
        for (int i = 0; i < numberOfTransfers; i++) {
            final UUID from = (i % 2 == 0) ? wallet1 : wallet2;
            final UUID to = (i % 2 == 0) ? wallet2 : wallet1;

            executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await();

                    TransferRequest request = new TransferRequest(from, to, transferAmount);
                    MvcResult result = mockMvc.perform(post(BASE_URL + "/transfers")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(request)))
                            .andReturn();

                    if (result.getResponse().getStatus() == 200) {
                        successCount.incrementAndGet();
                    }
                } catch (Exception e) {
                    // Ignore
                }
            });
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(60, TimeUnit.SECONDS));

        // All transfers should succeed
        assertEquals(numberOfTransfers, successCount.get(), "All transfers should succeed");

        // Total balance should remain 1000 (500 + 500)
        BigDecimal balance1 = getBalance(wallet1);
        BigDecimal balance2 = getBalance(wallet2);
        assertEquals(new BigDecimal("1000.00"), balance1.add(balance2), 
                "Total balance should remain unchanged");
    }

    @Test
    @DisplayName("Should maintain consistency with mixed concurrent operations")
    void shouldMaintainConsistencyWithMixedOperations() throws Exception {
        UUID walletId = createWallet("mixed-ops-user");
        depositFunds(walletId, new BigDecimal("1000.00"));

        int numberOfOperations = 50;
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch latch = new CountDownLatch(numberOfOperations);

        AtomicInteger deposits = new AtomicInteger(0);
        AtomicInteger withdrawals = new AtomicInteger(0);

        for (int i = 0; i < numberOfOperations; i++) {
            final int operation = i % 2; // Alternate between deposit and withdrawal

            executor.submit(() -> {
                try {
                    latch.countDown();
                    latch.await();

                    if (operation == 0) {
                        // Deposit 10
                        DepositRequest request = new DepositRequest(new BigDecimal("10.00"));
                        MvcResult result = mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/deposits")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(request)))
                                .andReturn();
                        if (result.getResponse().getStatus() == 200) {
                            deposits.incrementAndGet();
                        }
                    } else {
                        // Withdraw 10
                        WithdrawRequest request = new WithdrawRequest(new BigDecimal("10.00"));
                        MvcResult result = mockMvc.perform(post(BASE_URL + "/wallets/" + walletId + "/withdrawals")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(objectMapper.writeValueAsString(request)))
                                .andReturn();
                        if (result.getResponse().getStatus() == 200) {
                            withdrawals.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    // Ignore
                }
            });
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(60, TimeUnit.SECONDS));

        // Calculate expected balance
        BigDecimal expectedBalance = new BigDecimal("1000.00")
                .add(new BigDecimal("10.00").multiply(BigDecimal.valueOf(deposits.get())))
                .subtract(new BigDecimal("10.00").multiply(BigDecimal.valueOf(withdrawals.get())));

        BigDecimal actualBalance = getBalance(walletId);
        assertEquals(expectedBalance, actualBalance, "Balance should match expected value");

        // Verify transaction count matches
        long transactionCount = transactionRepository.countByWalletId(walletId);
        assertEquals(deposits.get() + withdrawals.get() + 1, transactionCount, 
                "Transaction count should match (including initial deposit)");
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

    private BigDecimal getBalance(UUID walletId) throws Exception {
        MvcResult result = mockMvc.perform(get(BASE_URL + "/wallets/" + walletId + "/balance"))
                .andExpect(status().isOk())
                .andReturn();

        BalanceResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), BalanceResponse.class);
        return response.getBalance();
    }

    private void verifyBalance(UUID walletId, BigDecimal expectedBalance) throws Exception {
        BigDecimal actualBalance = getBalance(walletId);
        assertEquals(0, expectedBalance.compareTo(actualBalance),
                String.format("Expected balance %s but got %s", expectedBalance, actualBalance));
    }
}
