package com.yantu.servlet.stats;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.service.StatisticsService;
import com.yantu.service.impl.StatisticsServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/api/stats/plans"})
public class StatsPlansServlet extends HttpServlet {
    private final StatisticsService statisticsService;

    public StatsPlansServlet() {
        this(new StatisticsServiceImpl());
    }

    StatsPlansServlet(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                ApiResponse.ok(statisticsService.getPlanProgress(loginUser.getId())));
    }
}
