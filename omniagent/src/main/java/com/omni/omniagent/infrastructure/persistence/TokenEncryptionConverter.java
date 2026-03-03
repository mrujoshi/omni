package com.omni.omniagent.infrastructure.persistence;

import com.omni.omniagent.infrastructure.security.EncryptionServiceHolder;
import com.omni.omniagent.infrastructure.security.EncryptionService;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * JPA Attribute Converter that transparently encrypts/decrypts String fields
 * using AES-256-GCM via {@link EncryptionService}.
 */
@Converter
public class TokenEncryptionConverter implements AttributeConverter<String, String> {

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        return EncryptionServiceHolder.getInstance().encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        return EncryptionServiceHolder.getInstance().decrypt(dbData);
    }
}
