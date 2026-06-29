package com.yantu.ai.service;

import com.yantu.common.exception.BusinessException;
import com.yantu.plan.dto.PlanRequest;
import com.yantu.plan.service.PlanService;
import com.yantu.plan.vo.PlanResponse;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.service.WrongQuestionService;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
public class AiAssistantTools {
    public static final String USER_ID_KEY = "userId";
    public static final String IMAGE_PATH_KEY = "imagePath";
    public static final String TOOL_RESULTS_KEY = "toolResults";

    private final PlanService planService;
    private final WrongQuestionService wrongQuestionService;

    public AiAssistantTools(PlanService planService, WrongQuestionService wrongQuestionService) {
        this.planService = planService;
        this.wrongQuestionService = wrongQuestionService;
    }

    @Tool(name = "create_study_plan", description = "创建一个当前登录用户的学习计划。仅当用户明确要求创建或保存计划时调用。")
    public PlanResponse createStudyPlan(ToolContext toolContext,
                                        @ToolParam(description = "计划标题") String title,
                                        @ToolParam(description = "学习科目") String subject,
                                        @ToolParam(description = "每日目标学习分钟数，范围 1 到 1440") Integer dailyTargetMinutes,
                                        @ToolParam(required = false, description = "计划备注") String remark) {
        requireText(title, "计划标题不能为空");
        requireText(subject, "计划科目不能为空");
        if (dailyTargetMinutes == null || dailyTargetMinutes < 1 || dailyTargetMinutes > 1440) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "每日目标学习分钟数范围为1到1440");
        }
        Long userId = (Long) toolContext.getContext().get(USER_ID_KEY);
        PlanResponse response = planService.create(userId, new PlanRequest(title, subject, dailyTargetMinutes, remark));
        record(toolContext, response);
        return response;
    }

    @Tool(name = "create_wrong_question", description = "创建一个当前登录用户的错题记录。仅当用户明确要求整理、保存或创建错题时调用。")
    public WrongQuestionResponse createWrongQuestion(ToolContext toolContext,
                                                     @ToolParam(description = "科目") String subject,
                                                     @ToolParam(description = "错题标题") String title,
                                                     @ToolParam(required = false, description = "题干内容；如果用户上传了图片且无法识别题干，可以为空") String content,
                                                     @ToolParam(required = false, description = "答案") String answer,
                                                     @ToolParam(required = false, description = "解析") String analysis,
                                                     @ToolParam(required = false, description = "难度，EASY、MEDIUM 或 HARD") String difficulty) {
        requireText(subject, "错题科目不能为空");
        requireText(title, "错题标题不能为空");
        Long userId = (Long) toolContext.getContext().get(USER_ID_KEY);
        String imagePath = (String) toolContext.getContext().get(IMAGE_PATH_KEY);
        WrongQuestionResponse response = wrongQuestionService.createFromAi(userId,
                new WrongQuestionRequest(subject, title, content, answer, analysis,
                        StringUtils.hasText(difficulty) ? difficulty : "MEDIUM"),
                imagePath);
        record(toolContext, response);
        return response;
    }

    @SuppressWarnings("unchecked")
    private void record(ToolContext toolContext, Object result) {
        if (result == null) {
            return;
        }
        Object sink = toolContext.getContext().get(TOOL_RESULTS_KEY);
        if (sink instanceof List) {
            ((List<Object>) sink).add(result);
        }
    }

    private void requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
