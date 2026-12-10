package com.minishop.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class AiChatDTO {

    @NotBlank(message = "请输入您的问题")
    private String message;

    private List<MessageItem> history = new ArrayList<>();

    @Data
    public static class MessageItem {
        private String role;
        private String content;
    }
}
