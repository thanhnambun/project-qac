package com.ra.base_spring_boot.controller;

import com.ra.base_spring_boot.service.AiModerationClient;
import com.ra.base_spring_boot.dto.resp.AiModerationResponse;
import com.ra.base_spring_boot.dto.resp.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/test/moderation")
@RequiredArgsConstructor
public class ModerationTestController {

    private final AiModerationClient aiModerationClient;

    @PostMapping
    public ApiResponse<AiModerationResponse> testModeration(@RequestBody String content) {
        AiModerationResponse response = aiModerationClient.checkContent(content);
        return ApiResponse.success(response, "Kiểm tra AI hoàn tất");
    }
}
