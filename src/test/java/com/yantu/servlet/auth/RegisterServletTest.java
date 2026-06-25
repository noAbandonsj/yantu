package com.yantu.servlet.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.yantu.testsupport.ServletTestSupport;
import com.yantu.testsupport.ServletTestSupport.TestExchange;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.junit.jupiter.api.Test;

class RegisterServletTest {

    @Test
    void missingPasswordReturnsFormErrorInsteadOfNullPointerException() throws Exception {
        TestableRegisterServlet servlet = new TestableRegisterServlet();
        TestExchange exchange = ServletTestSupport.exchange("POST", "/auth/register")
                .parameter("username", "student01")
                .parameter("confirmPassword", "abc12345")
                .parameter("nickname", "学生");

        servlet.post(exchange.request(), exchange.response());

        assertEquals("/WEB-INF/views/auth/register.jsp", exchange.forwardedPath());
        assertNotNull(exchange.requestAttribute("error"));
    }

    private static final class TestableRegisterServlet extends RegisterServlet {
        private void post(HttpServletRequest request, HttpServletResponse response)
                throws ServletException, IOException {
            doPost(request, response);
        }
    }
}
