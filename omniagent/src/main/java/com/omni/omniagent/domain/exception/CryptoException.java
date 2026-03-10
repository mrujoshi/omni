package com.omni.omniagent.domain.exception;

/**
 * Thrown when a cryptographic operation (encryption, decryption, key
 * derivation) fails.
 */
public class CryptoException extends RuntimeException {
    public CryptoException(String message) {
        super(message);
    }

    public CryptoException(String message, Throwable cause) {
        super(message, cause);
    }
}
