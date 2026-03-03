package com.ra.base_spring_boot.controller;

import com.ra.base_spring_boot.dto.req.ChatMessage;
import com.ra.base_spring_boot.service.ContentModerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
@Slf4j
public class ChatController {

    private final ContentModerationService contentModerationService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessage sendMessage(@Payload ChatMessage chatMessage) {
        try {
            // Kiểm duyệt nội dung bằng AI Layer (đã tích hợp trong service)
            contentModerationService.validateContent(chatMessage.getContent());

            log.info("Message from {}: {}", chatMessage.getSender(), chatMessage.getContent());
            return chatMessage;
        } catch (Exception e) {
            log.warn("Message rejected by AI: {}", e.getMessage());

            // Nếu bị chặn, gửi thông báo lỗi ngược lại cho người gửi (Private)
            ChatMessage errorMsg = ChatMessage.builder()
                    .sender("Hệ thống")
                    .content("Tin nhắn bị chặn: " + e.getMessage())
                    .type(ChatMessage.MessageType.ERROR)
                    .build();

            // Gửi riêng cho người gửi qua queue cá nhân (giả sử dùng theo username)
            messagingTemplate.convertAndSendToUser(chatMessage.getSender(), "/queue/errors", errorMsg);

            // Trả về null để không broadcast tin nhắn toxic ra public topic
            return null;
        }
    }

    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public ChatMessage addUser(@Payload ChatMessage chatMessage, SimpMessageHeaderAccessor headerAccessor) {
        // Thêm username vào websocket session
        if (headerAccessor.getSessionAttributes() != null) {
            headerAccessor.getSessionAttributes().put("username", chatMessage.getSender());
        }
        return chatMessage;
    }
}
