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

@WebServlet(urlPatterns = {"/api/stats/daily"})
public class StatsDailyServlet extends HttpServlet {
    private final StatisticsService statisticsService;

    public StatsDailyServlet() {
        this(new StatisticsServiceImpl());
    }

    StatsDailyServlet(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int days = WebUtil.parseIntWithDefault(request, "days", 7, 1, 366);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK,
                ApiResponse.ok(statisticsService.getDailyMinutes(loginUser.getId(), days)));
    }
}
