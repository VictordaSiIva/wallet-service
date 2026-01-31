package com.recargapay.walletservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Wallet Service application.
 * 
 * This microservice provides a RESTful API for managing user wallets,
 * supporting operations such as deposits, withdrawals, transfers,
 * and balance queries (including historical balances).
 * 
 * @author RecargaPay
 * @version 1.0.0
 */
@SpringBootApplication
public class WalletServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(WalletServiceApplication.class, args);
    }

}
