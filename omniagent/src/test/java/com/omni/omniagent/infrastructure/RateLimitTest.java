package com.omni.omniagent.infrastructure;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * TDD Test: Verifies token-bucket rate limiting on REST endpoints.
 *
 * <p>Scenario: A user sends 10 rapid-fire requests. With a bucket capacity
 * of 5, the first 5 should succeed (200) and requests 6–10 should be
 * rejected with HTTP 429 Too Many Requests.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class RateLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Burst test: 6th request from same user returns HTTP 429")
    void shouldReturn429WhenRateLimitExceeded() throws Exception {
        String userId = "burst-test-user-" + System.nanoTime();

        for (int i = 0; i < 10; i++) {
            ResultActions result = mockMvc.perform(
                    post("/api/v1/chat")
                            .header("X-User-ID", userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\": \"Hello #" + i + "\"}"));

            if (i < 5) {
                // First 5 requests should consume a token and reach the controller
                // (they may fail at the AI layer, but must NOT return 429)
                result.andExpect(status().is(not(429)));
            } else {
                // Requests 6–10 should be rate-limited
                result.andExpect(status().isTooManyRequests())
                      .andExpect(jsonPath("$.code").value("RATE_LIMITED"));
            }
        }
    }

    @Test
    @DisplayName("Different users get independent buckets")
    void differentUsersHaveIndependentBuckets() throws Exception {
        String userA = "user-A-" + System.nanoTime();
        String userB = "user-B-" + System.nanoTime();

        // User A exhausts their bucket
        for (int i = 0; i < 6; i++) {
            mockMvc.perform(
                    post("/api/v1/chat")
                            .header("X-User-ID", userA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"message\": \"A-" + i + "\"}"));
        }

        // User B should still have their own fresh bucket — first request should NOT be 429
        mockMvc.perform(
                post("/api/v1/chat")
                        .header("X-User-ID", userB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"B-first\"}"))
                .andExpect(status().is(not(429)));
    }
}
