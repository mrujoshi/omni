package com.omni.omniagent.infrastructure.security;

import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

/**
 * Static holder that provides access to the Spring-managed
 * {@link EncryptionService}
 * from non-Spring-managed contexts (e.g., JPA AttributeConverters instantiated
 * by Hibernate).
 */
@Component
public class EncryptionServiceHolder implements ApplicationListener<ContextRefreshedEvent> {

    private static EncryptionService instance;

    private final EncryptionService encryptionService;

    public EncryptionServiceHolder(EncryptionService encryptionService) {
        this.encryptionService = encryptionService;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        instance = encryptionService;
    }

    public static EncryptionService getInstance() {
        if (instance == null) {
            throw new IllegalStateException("EncryptionService has not been initialized. " +
                    "Ensure the Spring context is fully loaded.");
        }
        return instance;
    }
}
