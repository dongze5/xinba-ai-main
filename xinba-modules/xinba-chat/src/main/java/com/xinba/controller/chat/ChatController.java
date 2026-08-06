package com.xinba.controller.chat;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.xinba.common.chat.domain.dto.request.AgentChatRequest;
import com.xinba.common.chat.domain.dto.request.ChatRequest;
import com.xinba.common.core.domain.R;
import com.xinba.service.chat.impl.ChatServiceFacade;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;


/**
 * 聊天管理
 *
 * @author ageerle@163.com
 * @date 2023-03-01
 */
@Controller
@Slf4j
@RequiredArgsConstructor
@RequestMapping("/chat")
public class ChatController {

    private final ChatServiceFacade chatService;

    /**
     * 聊天接口
     */
    @PostMapping("/send")
    @ResponseBody
    public SseEmitter sseChat(@RequestBody @Valid ChatRequest chatRequest) {
        return chatService.sseChat(chatRequest);
    }

    /**
     * 停止当前流式生成
     * 前端 abort 只断开了 HTTP 连接，后端 Dify 流仍会跑完并保存/扣积分；
     * 此接口通知后端立即中断当前活跃的 Dify 流式任务，实现真正的停止
     */
    @PostMapping("/stop")
    @ResponseBody
    public R<Void> stopChat() {
        chatService.stopCurrentChat();
        return R.ok();
    }

}
