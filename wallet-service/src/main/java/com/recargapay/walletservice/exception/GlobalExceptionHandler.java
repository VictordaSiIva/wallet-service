package com.recargapay.walletservice.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Global exception handler for the Wallet Service API.
 * 
 * This class provides centralized exception handling across all controllers,
 * ensuring consistent error responses and proper HTTP status codes.
 * All exceptions are logged for monitoring and debugging purposes.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles WalletNotFoundException.
     * Returns 404 Not Found when a requested wallet does not exist.
     */
    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleWalletNotFound(WalletNotFoundException ex) {
        logger.warn("Wallet not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, "WALLET_NOT_FOUND", ex.getMessage());
    }

    /**
     * Handles InsufficientFundsException.
     * Returns 422 Unprocessable Entity when a wallet has insufficient funds.
     */
    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<Map<String, Object>> handleInsufficientFunds(InsufficientFundsException ex) {
        logger.warn("Insufficient funds: {}", ex.getMessage());
        Map<String, Object> response = buildErrorBody(HttpStatus.UNPROCESSABLE_ENTITY, 
                "INSUFFICIENT_FUNDS", ex.getMessage());
        response.put("requestedAmount", ex.getRequestedAmount());
        response.put("availableBalance", ex.getAvailableBalance());
        return new ResponseEntity<>(response, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    /**
     * Handles DuplicateWalletException.
     * Returns 409 Conflict when attempting to create a duplicate wallet.
     */
    @ExceptionHandler(DuplicateWalletException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateWallet(DuplicateWalletException ex) {
        logger.warn("Duplicate wallet: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, "DUPLICATE_WALLET", ex.getMessage());
    }

    /**
     * Handles DuplicateTransactionException.
     * Returns 409 Conflict when a transaction with the same reference ID exists.
     */
    @ExceptionHandler(DuplicateTransactionException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateTransaction(DuplicateTransactionException ex) {
        logger.warn("Duplicate transaction: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, "DUPLICATE_TRANSACTION", ex.getMessage());
    }

    /**
     * Handles InvalidAmountException.
     * Returns 400 Bad Request when an invalid amount is provided.
     */
    @ExceptionHandler(InvalidAmountException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidAmount(InvalidAmountException ex) {
        logger.warn("Invalid amount: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", ex.getMessage());
    }

    /**
     * Handles SameWalletTransferException.
     * Returns 400 Bad Request when attempting to transfer to the same wallet.
     */
    @ExceptionHandler(SameWalletTransferException.class)
    public ResponseEntity<Map<String, Object>> handleSameWalletTransfer(SameWalletTransferException ex) {
        logger.warn("Same wallet transfer: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "SAME_WALLET_TRANSFER", ex.getMessage());
    }

    /**
     * Handles validation errors from @Valid annotations.
     * Returns 400 Bad Request with details about validation failures.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        logger.warn("Validation error: {}", ex.getMessage());
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            fieldErrors.put(error.getField(), error.getDefaultMessage())
        );
        Map<String, Object> response = buildErrorBody(HttpStatus.BAD_REQUEST, 
                "VALIDATION_ERROR", "Request validation failed");
        response.put("fieldErrors", fieldErrors);
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    /**
     * Handles type mismatch errors (e.g., invalid UUID format).
     * Returns 400 Bad Request.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        logger.warn("Type mismatch: {}", ex.getMessage());
        String message = String.format("Invalid value '%s' for parameter '%s'", 
                ex.getValue(), ex.getName());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", message);
    }

    /**
     * Handles malformed JSON in request body.
     * Returns 400 Bad Request.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        logger.warn("Message not readable: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST", 
                "Request body is malformed or missing");
    }

    /**
     * Handles IllegalArgumentException.
     * Returns 400 Bad Request.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        logger.warn("Illegal argument: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT", ex.getMessage());
    }

    /**
     * Handles all other uncaught exceptions.
     * Returns 500 Internal Server Error.
     * The actual error details are logged but not exposed to the client for security.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        logger.error("Unexpected error occurred", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", 
                "An unexpected error occurred. Please try again later.");
    }

    /**
     * Builds a standard error response body.
     */
    private Map<String, Object> buildErrorBody(HttpStatus status, String code, String message) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("code", code);
        body.put("message", message);
        return body;
    }

    /**
     * Builds a complete error response with body and status.
     */
    private ResponseEntity<Map<String, Object>> buildErrorResponse(HttpStatus status, 
                                                                    String code, String message) {
        return new ResponseEntity<>(buildErrorBody(status, code, message), status);
    }
}
