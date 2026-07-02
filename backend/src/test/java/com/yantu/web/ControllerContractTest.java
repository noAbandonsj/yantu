package com.yantu.web;

import com.yantu.admin.controller.AdminResourceController;
import com.yantu.admin.controller.AdminUserController;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.service.PrivateResourceService;
import com.yantu.resource.service.ResourceService;
import com.yantu.resource.vo.PrivateResourceResponse;
import com.yantu.resource.vo.ResourceResponse;
import com.yantu.security.LoginUser;
import com.yantu.settings.controller.SystemSettingController;
import com.yantu.settings.dto.SystemSettingRequest;
import com.yantu.settings.service.SystemSettingService;
import com.yantu.settings.vo.SystemSettingResponse;
import com.yantu.user.service.UserService;
import com.yantu.wrong.controller.WrongQuestionController;
import com.yantu.wrong.dto.WrongQuestionRequest;
import com.yantu.wrong.service.WrongQuestionService;
import com.yantu.wrong.vo.WrongQuestionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ControllerContractTest {
    private ResourceService resourceService;
    private PrivateResourceService privateResourceService;
    private WrongQuestionService wrongQuestionService;
    private SystemSettingService settingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        resourceService = mock(ResourceService.class);
        privateResourceService = mock(PrivateResourceService.class);
        wrongQuestionService = mock(WrongQuestionService.class);
        settingService = mock(SystemSettingService.class);
        UserService userService = mock(UserService.class);

        mockMvc = MockMvcBuilders.standaloneSetup(
                        new com.yantu.resource.controller.ResourceController(resourceService),
                        new com.yantu.resource.controller.PrivateResourceController(privateResourceService),
                        new WrongQuestionController(wrongQuestionService),
                        new AdminUserController(userService),
                        new AdminResourceController(resourceService),
                        new SystemSettingController(settingService))
                .setCustomArgumentResolvers(loginUserResolver())
                .build();
    }

    @Test
    void resourceUploadAcceptsMultipartFieldsUsedByFrontend() throws Exception {
        when(resourceService.upload(eq(2L), any(ResourceUploadRequest.class), any(MultipartFile.class)))
                .thenReturn(new ResourceResponse(10L, "资料", "英语", "说明", "demo.pdf",
                        12L, "pdf", 2L, "PENDING", null, 0, null));

        MockMultipartFile file = new MockMultipartFile("file", "demo.pdf", "application/pdf", "demo".getBytes());

        mockMvc.perform(multipart("/api/resources")
                        .file(file)
                        .param("title", "资料")
                        .param("category", "英语")
                        .param("description", "说明"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("资料"));
    }

    @Test
    void privateResourceRoutesUseAuthenticatedUser() throws Exception {
        when(privateResourceService.upload(eq(2L), any(ResourceUploadRequest.class), any(MultipartFile.class)))
                .thenReturn(new PrivateResourceResponse(10L, "私有资料", "英语", "说明", "demo.pdf",
                        12L, "pdf", "UNPUBLISHED", null, null));
        when(privateResourceService.requestPublish(eq(2L), eq(10L), any()))
                .thenReturn(new PrivateResourceResponse(10L, "私有资料", "英语", "说明", "demo.pdf",
                        12L, "pdf", "PENDING", null, null));

        MockMultipartFile file = new MockMultipartFile("file", "demo.pdf", "application/pdf", "demo".getBytes());

        mockMvc.perform(multipart("/api/private-resources")
                        .file(file)
                        .param("title", "私有资料")
                        .param("category", "英语")
                        .param("description", "说明"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishStatus").value("UNPUBLISHED"));

        mockMvc.perform(post("/api/private-resources/10/publish-requests")
                        .contentType("application/json")
                        .content("""
                                {
                                  "title": "公开资料",
                                  "category": "英语",
                                  "description": "公开说明"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.publishStatus").value("PENDING"));
    }

    @Test
    void wrongQuestionUploadAcceptsMultipartFieldsUsedByFrontend() throws Exception {
        when(wrongQuestionService.create(eq(2L), any(WrongQuestionRequest.class), any()))
                .thenReturn(new WrongQuestionResponse(11L, "数学", "极限题", "题目", "1",
                        "解析", null, "UNREVIEWED", "MEDIUM",
                        LocalDateTime.of(2026, 6, 28, 9, 0)));

        mockMvc.perform(multipart("/api/wrong-questions")
                        .param("subject", "数学")
                .param("title", "极限题")
                .param("content", "题目")
                .param("difficulty", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("极限题"))
                .andExpect(jsonPath("$.data.createdAt").value("2026-06-28T09:00:00"));
    }

    @Test
    void adminListRoutesExistForFrontendPages() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/resources"))
                .andExpect(status().isOk());
    }

    @Test
    void wrongQuestionExportEmitsRfc5987FilenameOnly() throws Exception {
        when(wrongQuestionService.exportHtml(eq(2L), any(), any())).thenReturn("<html/>".getBytes());

        mockMvc.perform(get("/api/wrong-questions/export"))
                // RFC 5987 / RFC 6266 form: the only filename parameter
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename*=UTF-8''%E9%94%99%E9%A2%98%E6%9C%AC.html"));
    }

    @Test
    void settingsRoutesUseAuthenticatedUser() throws Exception {
        when(settingService.get(2L)).thenReturn(new SystemSettingResponse(
                List.of("数学", "英语"), "数学", "none", false, 25, "ink"));

        mockMvc.perform(get("/api/settings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.defaultSubject").value("数学"));

        verify(settingService).get(2L);
    }

    @Test
    void settingsUpdateAcceptsFrontendPayload() throws Exception {
        when(settingService.save(eq(2L), any(SystemSettingRequest.class)))
                .thenReturn(new SystemSettingResponse(List.of("数学", "英语"), "英语",
                        "piano_spirited_away", true, 45, "night"));

        mockMvc.perform(put("/api/settings")
                        .contentType("application/json")
                        .content("""
                                {
                                  "subjects": ["数学", "英语"],
                                  "defaultSubject": "英语",
                                  "musicId": "piano_spirited_away",
                                  "musicEnabled": true,
                                  "defaultPomodoroMinutes": 45,
                                  "theme": "night"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.musicId").value("piano_spirited_away"))
                .andExpect(jsonPath("$.data.theme").value("night"));

        verify(settingService).save(eq(2L), argThat(req -> req.subjects().contains("英语")
                && req.defaultPomodoroMinutes().equals(45)
                && req.musicEnabled()));
    }

    private HandlerMethodArgumentResolver loginUserResolver() {
        return new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                        && parameter.getParameterType().equals(LoginUser.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return new LoginUser(2L, "student", "学生", "STUDENT");
            }
        };
    }
}
