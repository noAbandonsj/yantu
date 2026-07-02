package com.yantu.ai.controller;

import com.yantu.ai.dto.AiConversationRequest;
import com.yantu.ai.service.AiAssistantService;
import com.yantu.ai.service.AiConversationService;
import com.yantu.ai.vo.AiConversationResponse;
import com.yantu.ai.vo.AiMessageResponse;
import com.yantu.common.api.ApiResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.security.LoginUser;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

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

    @DeleteMapping("/conversations/{id}")
    public ApiResponse<Void> deleteConversation(@AuthenticationPrincipal LoginUser user,
                                                @PathVariable Long id) {
        conversationService.delete(user.id(), id);
        return ApiResponse.success(null);
    }

    @PostMapping(value = "/conversations/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<AiStreamEvent>> send(@AuthenticationPrincipal LoginUser user,
                                                     @PathVariable Long id,
                                                     @RequestParam(required = false) String content,
                                                     @RequestPart(required = false) MultipartFile image) {
        AiAssistantService.StreamResult result;
        try {
            result = assistantService.streamSend(user.id(), id, content, image);
        } catch (BusinessException ex) {
            return Flux.just(event("error", AiStreamEvent.error(ex.getMessage())));
        }

        StringBuilder fullText = new StringBuilder();
        Flux<ServerSentEvent<AiStreamEvent>> chunks = result.contentStream()
                .filter(StringUtils::hasLength)
                .map(chunk -> {
                    fullText.append(chunk);
                    return event("chunk", AiStreamEvent.chunk(chunk));
                });

        return chunks.concatWith(Flux.defer(() -> {
                    if (!StringUtils.hasText(fullText)) {
                        return Flux.just(event("error", AiStreamEvent.error("AI没有返回内容")));
                    }
                    AiMessageResponse assistantMessage = assistantService.saveAssistantResponse(user.id(), id, fullText.toString());
                    return Flux.just(event("done", AiStreamEvent.done(assistantMessage, List.copyOf(result.toolResults()))));
                }))
                .onErrorResume(ex -> Flux.just(event("error", AiStreamEvent.error(message(ex)))));
    }

    private ServerSentEvent<AiStreamEvent> event(String event, AiStreamEvent data) {
        return ServerSentEvent.builder(data).event(event).build();
    }

    private String message(Throwable ex) {
        if (ex instanceof BusinessException businessException) {
            return businessException.getMessage();
        }
        return "AI调用失败";
    }

    public record AiStreamEvent(String type, String text, AiMessageResponse assistantMessage,
                                List<Object> toolResults, String message) {
        public static AiStreamEvent chunk(String text) {
            return new AiStreamEvent("chunk", text, null, null, null);
        }

        public static AiStreamEvent done(AiMessageResponse assistantMessage, List<Object> toolResults) {
            return new AiStreamEvent("done", null, assistantMessage, toolResults, null);
        }

        public static AiStreamEvent error(String message) {
            return new AiStreamEvent("error", null, null, null, message);
        }
    }
}
