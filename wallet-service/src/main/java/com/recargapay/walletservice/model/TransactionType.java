package com.recargapay.walletservice.model;

/**
 * Enumeration of possible transaction types in the wallet system.
 * 
 * Each transaction type represents a specific kind of monetary operation
 * that can be performed on a wallet. This classification is essential
 * for auditing and reporting purposes.
 */
public enum TransactionType {
    
    /**
     * Represents a deposit operation where funds are added to a wallet.
     * The amount is always positive for this transaction type.
     */
    DEPOSIT,
    
    /**
     * Represents a withdrawal operation where funds are removed from a wallet.
     * The amount is always negative for this transaction type.
     */
    WITHDRAWAL,
    
    /**
     * Represents an incoming transfer where funds are received from another wallet.
     * The amount is always positive for this transaction type.
     */
    TRANSFER_IN,
    
    /**
     * Represents an outgoing transfer where funds are sent to another wallet.
     * The amount is always negative for this transaction type.
     */
    TRANSFER_OUT
}
