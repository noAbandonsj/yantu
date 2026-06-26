package com.yantu.web;

import com.yantu.admin.controller.AdminResourceController;
import com.yantu.admin.controller.AdminUserController;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.service.ResourceService;
import com.yantu.resource.vo.ResourceResponse;
import com.yantu.security.LoginUser;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ControllerContractTest {
    private ResourceService resourceService;
    private WrongQuestionService wrongQuestionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        resourceService = mock(ResourceService.class);
        wrongQuestionService = mock(WrongQuestionService.class);
        UserService userService = mock(UserService.class);

        mockMvc = MockMvcBuilders.standaloneSetup(
                        new com.yantu.resource.controller.ResourceController(resourceService),
                        new WrongQuestionController(wrongQuestionService),
                        new AdminUserController(userService),
                        new AdminResourceController(resourceService))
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
    void wrongQuestionUploadAcceptsMultipartFieldsUsedByFrontend() throws Exception {
        when(wrongQuestionService.create(eq(2L), any(WrongQuestionRequest.class), any()))
                .thenReturn(new WrongQuestionResponse(11L, "数学", "极限题", "题目", "1",
                        "解析", null, "UNREVIEWED", "MEDIUM"));

        mockMvc.perform(multipart("/api/wrong-questions")
                        .param("subject", "数学")
                        .param("title", "极限题")
                        .param("content", "题目")
                        .param("difficulty", "MEDIUM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("极限题"));
    }

    @Test
    void adminListRoutesExistForFrontendPages() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/resources"))
                .andExpect(status().isOk());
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
