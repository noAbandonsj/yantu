package com.yantu.wrong.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.common.api.PageResponse;
import com.yantu.security.LoginUser;
import com.yantu.wrong.dto.MasteryRequest;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.service.WrongQuestionService;
import com.yantu.wrong.vo.WrongQuestionResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/wrong-questions")
public class WrongQuestionController {
    private final WrongQuestionService wrongQuestionService;

    public WrongQuestionController(WrongQuestionService wrongQuestionService) {
        this.wrongQuestionService = wrongQuestionService;
    }

    @GetMapping
    public ApiResponse<PageResponse<WrongQuestionResponse>> list(@AuthenticationPrincipal LoginUser user,
                                                                 @RequestParam(defaultValue = "1") int page,
                                                                 @RequestParam(defaultValue = "10") int size,
                                                                 @RequestParam(required = false) String subject,
                                                                 @RequestParam(required = false) String masteryStatus,
                                                                 @RequestParam(required = false) String keyword) {
        return ApiResponse.success(wrongQuestionService.list(user.id(), page, size, subject, masteryStatus, keyword));
    }

    @PostMapping
    public ApiResponse<WrongQuestionResponse> create(@AuthenticationPrincipal LoginUser user,
                                                     @Valid @ModelAttribute WrongQuestionRequest request,
                                                     @RequestPart(value = "image", required = false) MultipartFile image) {
        return ApiResponse.success(wrongQuestionService.create(user.id(), request, image));
    }

    @PutMapping("/{id}")
    public ApiResponse<WrongQuestionResponse> update(@AuthenticationPrincipal LoginUser user,
                                                     @PathVariable Long id,
                                                     @Valid @ModelAttribute WrongQuestionRequest request,
                                                     @RequestPart(value = "image", required = false) MultipartFile image) {
        return ApiResponse.success(wrongQuestionService.update(user.id(), id, request, image));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        wrongQuestionService.delete(user.id(), id);
        return ApiResponse.success(null);
    }

    @PatchMapping("/{id}/mastery")
    public ApiResponse<WrongQuestionResponse> mastery(@AuthenticationPrincipal LoginUser user,
                                                      @PathVariable Long id,
                                                      @Valid @org.springframework.web.bind.annotation.RequestBody MasteryRequest request) {
        return ApiResponse.success(wrongQuestionService.updateMastery(user.id(), id, request));
    }
}
