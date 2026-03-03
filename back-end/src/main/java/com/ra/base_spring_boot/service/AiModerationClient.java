package com.ra.base_spring_boot.service;

import com.ra.base_spring_boot.dto.resp.AiModerationResponse;

public interface AiModerationClient {
    AiModerationResponse checkContent(String content);
}
