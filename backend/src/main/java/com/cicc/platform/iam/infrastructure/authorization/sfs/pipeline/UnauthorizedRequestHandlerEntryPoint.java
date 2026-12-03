package com.cicc.platform.iam.infrastructure.authorization.sfs.pipeline;

import com.cicc.platform.shared.application.result.ApplicationError;
import com.cicc.platform.shared.interfaces.rest.transform.ProblemDetailFromApplicationErrorAssembler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Answers 401 with the same RFC 9457 problem detail the rest of the API uses, when a protected
 * endpoint is called without a valid token.
 */
@Component
@Slf4j
public class UnauthorizedRequestHandlerEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authenticationException) throws IOException {
        log.debug("Unauthorized request to {}: {}", request.getRequestURI(), authenticationException.getMessage());
        var problemDetail = ProblemDetailFromApplicationErrorAssembler.toProblemDetailFromApplicationError(
                ApplicationError.unauthorized("A valid Bearer token is required"));
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(toJson(problemDetail.getType().toString(), problemDetail.getTitle(), problemDetail.getDetail(), request.getRequestURI()));
    }

    private static String toJson(String type, String title, String detail, String instance) {
        return "{\"type\":\"%s\",\"title\":\"%s\",\"status\":401,\"detail\":\"%s\",\"instance\":\"%s\",\"code\":\"UNAUTHORIZED\"}"
                .formatted(escape(type), escape(title), escape(detail), escape(instance));
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
