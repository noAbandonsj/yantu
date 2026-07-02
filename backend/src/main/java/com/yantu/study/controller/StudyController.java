package com.yantu.study.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.study.dto.CheckinRequest;
import com.yantu.study.dto.ManualRecordRequest;
import com.yantu.study.dto.TimerRecordRequest;
import com.yantu.study.dto.TimerStartRequest;
import com.yantu.study.service.StudyService;
import com.yantu.study.vo.CheckinResponse;
import com.yantu.study.vo.StudyRecordResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class StudyController {
    private final StudyService studyService;

    public StudyController(StudyService studyService) {
        this.studyService = studyService;
    }

    @GetMapping("/api/study-records/running")
    public ApiResponse<StudyRecordResponse> running(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(studyService.running(user.id()));
    }

    @PostMapping("/api/study-records/timer/start")
    public ApiResponse<StudyRecordResponse> start(@AuthenticationPrincipal LoginUser user,
                                                  @Valid @RequestBody TimerStartRequest request) {
        return ApiResponse.success(studyService.startTimer(user.id(), request));
    }

    @PostMapping("/api/study-records/timer/complete")
    public ApiResponse<StudyRecordResponse> complete(@AuthenticationPrincipal LoginUser user,
                                                     @Valid @RequestBody TimerRecordRequest request) {
        return ApiResponse.success(studyService.completeTimer(user.id(), request));
    }

    @PostMapping("/api/study-records/timer/cancel")
    public ApiResponse<StudyRecordResponse> cancel(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody TimerRecordRequest request) {
        return ApiResponse.success(studyService.cancelTimer(user.id(), request));
    }

    @PostMapping("/api/study-records/timer/pause")
    public ApiResponse<StudyRecordResponse> pause(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody TimerRecordRequest request) {
        return ApiResponse.success(studyService.pauseTimer(user.id(), request));
    }

    @PostMapping("/api/study-records/timer/resume")
    public ApiResponse<StudyRecordResponse> resume(@AuthenticationPrincipal LoginUser user,
                                                    @Valid @RequestBody TimerRecordRequest request) {
        return ApiResponse.success(studyService.resumeTimer(user.id(), request));
    }

    @PostMapping("/api/study-records/manual")
    public ApiResponse<StudyRecordResponse> manual(@AuthenticationPrincipal LoginUser user,
                                                   @Valid @RequestBody ManualRecordRequest request) {
        return ApiResponse.success(studyService.manual(user.id(), request));
    }

    @PostMapping("/api/checkins")
    public ApiResponse<Void> checkin(@AuthenticationPrincipal LoginUser user,
                                     @Valid @RequestBody CheckinRequest request) {
        studyService.checkin(user.id(), request);
        return ApiResponse.success(null);
    }

    @PutMapping("/api/checkins/{id}/remark")
    public ApiResponse<Void> updateCheckinRemark(@AuthenticationPrincipal LoginUser user,
                                                 @PathVariable Long id,
                                                 @Valid @RequestBody CheckinRequest request) {
        studyService.updateCheckinRemark(user.id(), id, request);
        return ApiResponse.success(null);
    }

    @GetMapping("/api/checkins/recent")
    public ApiResponse<List<CheckinResponse>> recentCheckins(@AuthenticationPrincipal LoginUser user,
                                                             @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(studyService.recentCheckins(user.id(), days));
    }
}
