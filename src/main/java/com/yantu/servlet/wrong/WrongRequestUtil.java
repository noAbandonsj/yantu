package com.yantu.servlet.wrong;

import com.yantu.dto.UploadedFile;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.Part;
import java.io.IOException;

final class WrongRequestUtil {
    private WrongRequestUtil() {
    }

    static UploadedFile uploadedFile(HttpServletRequest request, String name)
            throws ServletException, IOException {
        Part part = request.getPart(name);
        if (part == null || part.getSize() <= 0 || part.getSubmittedFileName() == null
                || part.getSubmittedFileName().isBlank()) {
            return null;
        }
        return new UploadedFile(
                part.getSubmittedFileName(),
                part.getContentType(),
                part.getSize(),
                part.getInputStream().readAllBytes());
    }

    static boolean checkbox(HttpServletRequest request, String name) {
        return "on".equals(request.getParameter(name)) || "true".equals(request.getParameter(name));
    }
}
