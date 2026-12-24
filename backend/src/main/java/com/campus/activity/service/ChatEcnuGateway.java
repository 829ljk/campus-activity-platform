package com.campus.activity.service;

import com.fasterxml.jackson.databind.node.ObjectNode;

public interface ChatEcnuGateway {
    boolean isConfigured();
    String completeJson(String systemPrompt, String userPrompt, ObjectNode responseSchema);
}
