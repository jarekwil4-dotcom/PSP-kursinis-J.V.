package com.repairshop.api.web;

import com.repairshop.api.dto.Requests;
import com.repairshop.api.dto.Responses.LoginResult;
import com.repairshop.api.dto.Responses.UserInfo;
import com.repairshop.api.security.AuthInterceptor;
import com.repairshop.api.security.LoginService;
import com.repairshop.api.security.TokenService;
import com.repairshop.model.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final LoginService loginService;
    private final TokenService tokens;

    public AuthController(LoginService loginService, TokenService tokens) {
        this.loginService = loginService;
        this.tokens = tokens;
    }

    /** POST /api/auth/login {"username":"anna","password":"demo123"} → token (no token needed for this one). */
    @PostMapping("/auth/login")
    public LoginResult login(@RequestBody Requests.Login body) {
        String username = BadRequestException.require(body.username(), "username");
        String password = BadRequestException.require(body.password(), "password");
        User user = loginService.login(username, password).orElseThrow(LoginFailedException::new);
        return new LoginResult(tokens.createToken(user), "Bearer", tokens.lifetimeSeconds(), UserInfo.from(user));
    }

    /** GET /api/me → who the token belongs to, including the organization (taken from the database). */
    @GetMapping("/me")
    public UserInfo me(@RequestAttribute(AuthInterceptor.CURRENT_USER) User user) {
        return UserInfo.from(user);
    }
}
