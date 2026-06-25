package com.yantu.servlet.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.User;
import com.yantu.service.UserService;
import com.yantu.testsupport.ServletTestSupport;
import com.yantu.testsupport.ServletTestSupport.TestExchange;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class PasswordServletTest {

    @Test
    void forwardsDirectlyToProfileViewAfterPasswordUpdate() throws Exception {
        FakeUserService userService = new FakeUserService();
        TestablePasswordServlet servlet = new TestablePasswordServlet(userService);
        TestExchange exchange = ServletTestSupport.exchange("POST", "/user/password")
                .sessionAttribute(WebUtil.LOGIN_USER, new LoginUserDTO(7L, "student01", "学生", "STUDENT"))
                .parameter("oldPassword", "abc12345")
                .parameter("newPassword", "def12345")
                .parameter("confirmPassword", "def12345");

        servlet.post(exchange.request(), exchange.response());

        assertEquals(1, userService.updatePasswordCalls);
        assertEquals("/WEB-INF/views/user/profile.jsp", exchange.forwardedPath());
        assertEquals("密码修改成功", exchange.requestAttribute("success"));
        assertNotNull(exchange.requestAttribute("user"));
    }

    private static final class TestablePasswordServlet extends PasswordServlet {
        private TestablePasswordServlet(UserService userService) {
            super(userService);
        }

        private void post(HttpServletRequest request, HttpServletResponse response)
                throws ServletException, IOException {
            doPost(request, response);
        }
    }

    private static final class FakeUserService implements UserService {
        private int updatePasswordCalls;

        @Override
        public User getUserById(Long id) {
            User user = new User();
            user.setId(id);
            user.setUsername("student01");
            user.setNickname("学生");
            user.setRole("STUDENT");
            user.setStatus("ACTIVE");
            return user;
        }

        @Override
        public void updateProfile(Long userId, String nickname, String email) {
            throw new AssertionError("Password flow must not update profile");
        }

        @Override
        public void updatePassword(Long userId, String oldPassword, String newPassword, String confirmPassword) {
            updatePasswordCalls++;
        }
    }
}
