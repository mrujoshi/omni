package com.omni.omniagent.domain.service;

import com.omni.omniagent.domain.exception.CryptoException;
import com.omni.omniagent.infrastructure.security.MasterKeyProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SecretServiceTest {

    private SecretService secretService;
    private MasterKeyProvider masterKeyProvider;

    @BeforeEach
    void setUp() {
        masterKeyProvider = Mockito.mock(MasterKeyProvider.class);
        // Returns a fixed 32-byte (256-bit) test key
        byte[] testKey = "this-is-a-32-byte-long-test-key!".getBytes();
        when(masterKeyProvider.getMasterKey()).thenReturn(testKey);

        secretService = new SecretService(masterKeyProvider);
    }

    @Test
    void encrypt_ShouldProduceDifferentCiphertextForSameInput() {
        String plaintext = "token123";
        String cipher1 = secretService.encrypt(plaintext);
        String cipher2 = secretService.encrypt(plaintext);

        assertNotNull(cipher1);
        assertNotNull(cipher2);
        assertNotEquals(cipher1, cipher2, "IV must be random and unique per call (Snowflake Test)");
    }

    @Test
    void decrypt_ShouldFailIfCiphertextIsTampered() {
        String original = secretService.encrypt("sensitive-data");
        // Tamper with the ciphertext (modifying the end of the string)
        String tampered = original.substring(0, original.length() - 5) + "abcde";

        assertThrows(CryptoException.class, () -> secretService.decrypt(tampered),
                "AES-GCM should detect tampering and throw CryptoException");
    }

    @Test
    void roundTrip_ShouldReturnOriginalPlaintext() {
        String original = "super-secret-oauth-token";
        String encrypted = secretService.encrypt(original);
        String decrypted = secretService.decrypt(encrypted);

        assertEquals(original, decrypted, "Round-trip encryption/decryption failed");
    }

    @Test
    void shouldHandleNullsGracefully() {
        assertNull(secretService.encrypt(null));
        assertNull(secretService.decrypt(null));
    }
}
