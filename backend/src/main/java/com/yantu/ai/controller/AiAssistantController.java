package com.yantu.ai.controller;

import com.yantu.ai.dto.AiConversationRequest;
import com.yantu.ai.service.AiAssistantService;
import com.yantu.ai.service.AiConversationService;
import com.yantu.ai.vo.AiAssistantResponse;
import com.yantu.ai.vo.AiConversationResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
public class AiAssistantController {
    private final AiConversationService conversationService;
    private final AiAssistantService assistantService;

    public AiAssistantController(AiConversationService conversationService, AiAssistantService assistantService) {
        this.conversationService = conversationService;
        this.assistantService = assistantService;
    }

    @GetMapping("/conversations")
    public ApiResponse<List<AiConversationResponse>> conversations(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(conversationService.list(user.id()));
    }

    @PostMapping("/conversations")
    public ApiResponse<AiConversationResponse> createConversation(@AuthenticationPrincipal LoginUser user,
                                                                  @RequestBody(required = false) AiConversationRequest request) {
        String title = request == null ? null : request.title();
        return ApiResponse.success(conversationService.create(user.id(), title));
    }

    @GetMapping("/conversations/{id}/messages")
    public ApiResponse<List<AiMessageResponse>> messages(@AuthenticationPrincipal LoginUser user,
                                                         @PathVariable Long id) {
        return ApiResponse.success(conversationService.messages(user.id(), id));
    }

    @PostMapping("/conversations/{id}/messages")
    public ApiResponse<AiAssistantResponse> send(@AuthenticationPrincipal LoginUser user,
                                                 @PathVariable Long id,
                                                 @RequestParam(required = false) String content,
                                                 @RequestPart(required = false) MultipartFile image) {
        return ApiResponse.success(assistantService.send(user.id(), id, content, image));
    }
}
