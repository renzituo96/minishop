package com.minishop.service;

import com.minishop.dto.AiChatDTO;
import com.minishop.vo.AiChatVO;

public interface AiChatService {

    AiChatVO chat(AiChatDTO dto);
}
