package com.omni.omniagent.application.dto;

import com.omni.omniagent.domain.model.EmailMessage;
import java.util.List;

/**
 * Group of emails belonging to a specific category.
 */
public record CategoryGroup(
    String categoryName,
    List<EmailMessage> emails,
    int count
) {}
