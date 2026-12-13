package com.repairshop.api.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repairshop.api.RepairSystemProvider;
import com.repairshop.api.dto.ApiError;
import com.repairshop.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * Runs before every /api/** request except login.
 * <ol>
 *   <li>reads the "Authorization: Bearer &lt;token&gt;" header and checks the token's signature and expiry;</li>
 *   <li>loads the user from the database by the id inside the token;</li>
 *   <li>stores the user in the request, where the controllers pick it up with
 *       {@code @RequestAttribute(CURRENT_USER)}.</li>
 * </ol>
 * So the organization a request works in ALWAYS comes from the logged-in user stored in the
 * database, never from anything the client sends in the URL or body.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String CURRENT_USER = "currentUser";
    private static final String BEARER = "Bearer ";

    private final TokenService tokens;
    private final RepairSystemProvider system;
    private final ObjectMapper json;

    public AuthInterceptor(TokenService tokens, RepairSystemProvider system, ObjectMapper json) {
        this.tokens = tokens;
        this.system = system;
        this.json = json;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return reject(request, response, "Log in first and send the token in the header \"Authorization: Bearer <token>\".");
        }
        OptionalInt userId = tokens.verify(header.substring(BEARER.length()).trim());
        if (userId.isEmpty()) {
            return reject(request, response, "The token is invalid or has expired. Log in again.");
        }
        Optional<User> user = system.findUser(userId.getAsInt());
        if (user.isEmpty()) {
            return reject(request, response, "The user of this token no longer exists.");
        }
        request.setAttribute(CURRENT_USER, user.get());
        return true;
    }

    private boolean reject(HttpServletRequest request, HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setHeader("WWW-Authenticate", "Bearer");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getWriter(), ApiError.of(HttpStatus.UNAUTHORIZED, message, request.getRequestURI()));
        return false;
    }
}
