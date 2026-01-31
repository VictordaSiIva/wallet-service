package com.recargapay.walletservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Data Transfer Object for wallet creation requests.
 * 
 * Contains the necessary information to create a new wallet for a user.
 * Validation constraints ensure that required fields are provided and
 * meet the expected format.
 */
public class CreateWalletRequest {

    /**
     * The external user identifier for whom the wallet is being created.
     * Must be non-blank and have a reasonable length.
     */
    @NotBlank(message = "User ID is required")
    @Size(min = 1, max = 255, message = "User ID must be between 1 and 255 characters")
    private String userId;

    /**
     * Default constructor for JSON deserialization.
     */
    public CreateWalletRequest() {
    }

    /**
     * Constructs a new CreateWalletRequest with the specified user ID.
     * 
     * @param userId the external user identifier
     */
    public CreateWalletRequest(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
