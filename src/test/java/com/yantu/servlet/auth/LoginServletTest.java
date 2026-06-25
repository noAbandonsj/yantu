package com.yantu.servlet.auth;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.yantu.dto.LoginUserDTO;
import com.yantu.service.AuthService;
import com.yantu.testsupport.ServletTestSupport;
import com.yantu.testsupport.ServletTestSupport.TestExchange;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class LoginServletTest {

    @Test
    void systemExceptionFromAuthServiceIsRethrownForExceptionFilter() {
        AuthService authService = new AuthService() {
            @Override
            public LoginUserDTO register(String username, String password, String nickname, String email) {
                throw new UnsupportedOperationException();
            }

            @Override
            public LoginUserDTO login(String username, String password) {
                throw new IllegalStateException("database down");
            }
        };
        TestableLoginServlet servlet = new TestableLoginServlet(authService);
        TestExchange exchange = ServletTestSupport.exchange("POST", "/auth/login")
                .parameter("username", "student01")
                .parameter("password", "abc12345");

        assertThrows(IllegalStateException.class, () -> servlet.post(exchange.request(), exchange.response()));
    }

    private static final class TestableLoginServlet extends LoginServlet {
        private TestableLoginServlet(AuthService authService) {
            super(authService);
        }

        private void post(HttpServletRequest request, HttpServletResponse response)
                throws ServletException, IOException {
            doPost(request, response);
        }
    }
}
