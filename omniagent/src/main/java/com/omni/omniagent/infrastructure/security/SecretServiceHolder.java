package com.omni.omniagent.infrastructure.security;

import com.omni.omniagent.domain.service.SecretService;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

/**
 * Static holder that provides access to the {@link SecretService}
 * from non-Spring contexts (like JPA AttributeConverters).
 */
@Component
public class SecretServiceHolder implements ApplicationListener<ContextRefreshedEvent> {

    private static SecretService instance;

    private final SecretService secretService;

    public SecretServiceHolder(SecretService secretService) {
        this.secretService = secretService;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        instance = secretService;
    }

    public static SecretService getInstance() {
        if (instance == null) {
            throw new IllegalStateException("SecretService has not been initialized.");
        }
        return instance;
    }
}
