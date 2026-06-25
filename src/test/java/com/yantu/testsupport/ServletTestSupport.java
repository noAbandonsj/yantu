package com.yantu.testsupport;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

public final class ServletTestSupport {
    private ServletTestSupport() {
    }

    public static TestExchange exchange(String method, String path) {
        return new TestExchange(method, path);
    }

    public static final class TestExchange {
        private final Map<String, String> parameters = new HashMap<>();
        private final Map<String, Object> requestAttributes = new HashMap<>();
        private final Map<String, Object> sessionAttributes = new HashMap<>();
        private final Map<String, String> headers = new HashMap<>();
        private final StringWriter responseBody = new StringWriter();
        private final HttpSession session;
        private final HttpServletRequest request;
        private final HttpServletResponse response;
        private String forwardedPath;
        private String redirectedUrl;
        private int status = 200;
        private boolean sessionInvalidated;

        private TestExchange(String method, String path) {
            this.session = proxy(HttpSession.class, new SessionHandler());
            this.request = proxy(HttpServletRequest.class, new RequestHandler(method, path));
            this.response = proxy(HttpServletResponse.class, new ResponseHandler());
        }

        public TestExchange parameter(String name, String value) {
            parameters.put(name, value);
            return this;
        }

        public TestExchange sessionAttribute(String name, Object value) {
            sessionAttributes.put(name, value);
            return this;
        }

        public TestExchange header(String name, String value) {
            headers.put(name, value);
            return this;
        }

        public HttpServletRequest request() {
            return request;
        }

        public HttpServletResponse response() {
            return response;
        }

        public String forwardedPath() {
            return forwardedPath;
        }

        public String redirectedUrl() {
            return redirectedUrl;
        }

        public Object requestAttribute(String name) {
            return requestAttributes.get(name);
        }

        public Object sessionAttribute(String name) {
            return sessionAttributes.get(name);
        }

        public int status() {
            return status;
        }

        public boolean isSessionInvalidated() {
            return sessionInvalidated;
        }

        private final class RequestHandler implements InvocationHandler {
            private final String methodName;
            private final String path;

            private RequestHandler(String methodName, String path) {
                this.methodName = methodName;
                this.path = path;
            }

            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                String name = method.getName();
                if ("getParameter".equals(name)) {
                    return parameters.get((String) args[0]);
                }
                if ("setAttribute".equals(name)) {
                    requestAttributes.put((String) args[0], args[1]);
                    return null;
                }
                if ("getAttribute".equals(name)) {
                    return requestAttributes.get((String) args[0]);
                }
                if ("getSession".equals(name)) {
                    if (args == null || args.length == 0) {
                        return session;
                    }
                    boolean create = (Boolean) args[0];
                    return create || !sessionAttributes.isEmpty() ? session : null;
                }
                if ("getRequestDispatcher".equals(name)) {
                    String dispatcherPath = (String) args[0];
                    return proxy(RequestDispatcher.class, new DispatcherHandler(dispatcherPath));
                }
                if ("getContextPath".equals(name)) {
                    return "/yantu";
                }
                if ("getRequestURI".equals(name)) {
                    return "/yantu" + path;
                }
                if ("getMethod".equals(name)) {
                    return methodName;
                }
                if ("getHeader".equals(name)) {
                    return headers.get((String) args[0]);
                }
                return defaultValue(method.getReturnType());
            }
        }

        private final class SessionHandler implements InvocationHandler {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                String name = method.getName();
                if ("getAttribute".equals(name)) {
                    return sessionAttributes.get((String) args[0]);
                }
                if ("setAttribute".equals(name)) {
                    sessionAttributes.put((String) args[0], args[1]);
                    return null;
                }
                if ("removeAttribute".equals(name)) {
                    sessionAttributes.remove((String) args[0]);
                    return null;
                }
                if ("invalidate".equals(name)) {
                    sessionInvalidated = true;
                    sessionAttributes.clear();
                    return null;
                }
                if ("getId".equals(name)) {
                    return "test-session";
                }
                return defaultValue(method.getReturnType());
            }
        }

        private final class ResponseHandler implements InvocationHandler {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) throws IOException {
                String name = method.getName();
                if ("sendRedirect".equals(name)) {
                    redirectedUrl = (String) args[0];
                    return null;
                }
                if ("setStatus".equals(name)) {
                    status = (Integer) args[0];
                    return null;
                }
                if ("getStatus".equals(name)) {
                    return status;
                }
                if ("getWriter".equals(name)) {
                    return new PrintWriter(responseBody);
                }
                return defaultValue(method.getReturnType());
            }
        }

        private final class DispatcherHandler implements InvocationHandler {
            private final String path;

            private DispatcherHandler(String path) {
                this.path = path;
            }

            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if ("forward".equals(method.getName())) {
                    forwardedPath = path;
                    ServletRequest ignoredRequest = (ServletRequest) args[0];
                    ServletResponse ignoredResponse = (ServletResponse) args[1];
                    return null;
                }
                return defaultValue(method.getReturnType());
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }

    private static Object defaultValue(Class<?> returnType) {
        if (returnType == Void.TYPE) {
            return null;
        }
        if (returnType == Boolean.TYPE) {
            return false;
        }
        if (returnType == Integer.TYPE) {
            return 0;
        }
        if (returnType == Long.TYPE) {
            return 0L;
        }
        if (returnType == Double.TYPE) {
            return 0.0d;
        }
        if (returnType == Float.TYPE) {
            return 0.0f;
        }
        if (returnType == Short.TYPE) {
            return (short) 0;
        }
        if (returnType == Byte.TYPE) {
            return (byte) 0;
        }
        if (returnType == Character.TYPE) {
            return '\0';
        }
        return null;
    }
}
