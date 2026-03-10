package com.omni.omniagent.infrastructure.security;

import com.github.javakeyring.Keyring;
import com.github.javakeyring.PasswordAccessException;
import com.omni.omniagent.domain.exception.CryptoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;

/**
 * Provides the 256-bit Master Key by fetching a password from the OS Keyring
 * and deriving a key using PBKDF2.
 */
@Component
public class MasterKeyProvider {

    @Value("${app.master-key-salt:omni-default-salt}")
    private String salt;

    /**
     * Retrieves the master key.
     * In a real OS environment, this fetches from Keychain (macOS) or DPAPI
     * (Windows).
     */
    public byte[] getMasterKey() {
        try {
            Keyring keyring = Keyring.create();
            String password = keyring.getPassword("OmniAgent", "MasterEncryptionKey");

            if (password == null) {
                // Fallback for development if keyring is not set up
                return deriveKey("dev-fallback-password".toCharArray());
            }

            return deriveKey(password.toCharArray());
        } catch (PasswordAccessException e) {
            // Keyring might not be accessible or key is missing
            return deriveKey("dev-fallback-password".toCharArray());
        } catch (Exception e) {
            throw new CryptoException("Failed to retrieve master key from Keyring", e);
        }
    }

    private byte[] deriveKey(char[] password) {
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            // 65536 iterations, 256-bit key
            KeySpec spec = new PBEKeySpec(password, salt.getBytes(), 65536, 256);
            return factory.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new CryptoException("Key derivation failed", e);
        }
    }
}
