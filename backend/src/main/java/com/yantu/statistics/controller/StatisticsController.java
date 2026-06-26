package com.yantu.statistics.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.security.LoginUser;
import com.yantu.statistics.service.StatisticsService;
import com.yantu.statistics.vo.DailyCheckinResponse;
import com.yantu.statistics.vo.DailyMinutesResponse;
import com.yantu.statistics.vo.OverviewResponse;
import com.yantu.statistics.vo.PlanProgressResponse;
import com.yantu.statistics.vo.SubjectMinutesResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/statistics")
public class StatisticsController {
    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/overview")
    public ApiResponse<OverviewResponse> overview(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(statisticsService.overview(user.id()));
    }

    @GetMapping("/daily")
    public ApiResponse<List<DailyMinutesResponse>> daily(@AuthenticationPrincipal LoginUser user,
                                                         @RequestParam(defaultValue = "7") int days) {
        return ApiResponse.success(statisticsService.daily(user.id(), days));
    }

    @GetMapping("/subjects")
    public ApiResponse<List<SubjectMinutesResponse>> subjects(@AuthenticationPrincipal LoginUser user,
                                                              @RequestParam(defaultValue = "month") String range) {
        return ApiResponse.success(statisticsService.subjects(user.id(), range));
    }

    @GetMapping("/checkins")
    public ApiResponse<List<DailyCheckinResponse>> checkins(@AuthenticationPrincipal LoginUser user,
                                                            @RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(statisticsService.checkins(user.id(), days));
    }

    @GetMapping("/plans")
    public ApiResponse<List<PlanProgressResponse>> plans(@AuthenticationPrincipal LoginUser user) {
        return ApiResponse.success(statisticsService.plans(user.id()));
    }
}
