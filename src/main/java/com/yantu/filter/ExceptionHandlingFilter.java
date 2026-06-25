package com.yantu.filter;

import com.yantu.dto.ApiResponse;
import com.yantu.exception.BusinessException;
import com.yantu.util.WebUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ExceptionHandlingFilter implements Filter {
    private static final Logger log = LoggerFactory.getLogger(ExceptionHandlingFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        try {
            chain.doFilter(request, response);
        } catch (BusinessException e) {
            handleBusinessException(httpRequest, httpResponse, e);
        } catch (Exception e) {
            handleUnexpectedException(httpRequest, httpResponse, e);
        }
    }

    private void handleBusinessException(
            HttpServletRequest request, HttpServletResponse response, BusinessException exception)
            throws IOException, ServletException {
        if (response.isCommitted()) {
            return;
        }
        if (WebUtil.isApiRequest(request)) {
            WebUtil.writeJson(
                    response,
                    exception.getHttpStatus(),
                    ApiResponse.fail(exception.getCode(), exception.getMessage()));
            return;
        }
        forwardErrorPage(request, response, exception.getHttpStatus(), exception.getMessage(), null);
    }

    private void handleUnexpectedException(
            HttpServletRequest request, HttpServletResponse response, Exception exception)
            throws IOException, ServletException {
        if (response.isCommitted()) {
            return;
        }
        String traceId = UUID.randomUUID().toString();
        log.error("Unhandled exception, traceId={}, path={}", traceId, WebUtil.getRequestPath(request), exception);
        if (WebUtil.isApiRequest(request)) {
            WebUtil.writeJson(response, 500, ApiResponse.fail("SYSTEM_ERROR", "系统异常，traceId=" + traceId));
            return;
        }
        forwardErrorPage(request, response, 500, "系统异常", traceId);
    }

    private void forwardErrorPage(
            HttpServletRequest request,
            HttpServletResponse response,
            int status,
            String message,
            String traceId)
            throws ServletException, IOException {
        response.setStatus(status);
        request.setAttribute("statusCode", status);
        request.setAttribute("errorMessage", message);
        request.setAttribute("traceId", traceId);
        String page = switch (status) {
            case 403 -> "/WEB-INF/views/error/403.jsp";
            case 404 -> "/WEB-INF/views/error/404.jsp";
            default -> "/WEB-INF/views/error/500.jsp";
        };
        request.getRequestDispatcher(page).forward(request, response);
    }
}
