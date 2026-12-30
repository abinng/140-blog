package dev.blog140.controller;

import dev.blog140.apis.SessionApis;
import dev.blog140.common.ApiResponse;
import dev.blog140.config.BlogSecurity;
import dev.blog140.domain.vo.SessionVO;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
public class SessionController implements SessionApis {
    private final BlogSecurity security;

    public SessionController(BlogSecurity security) {
        this.security = security;
    }

    @GetMapping("/api/v1/session")
    @Override
    public ApiResponse<SessionVO> session(Authentication auth, CsrfToken csrf) {
        return ApiResponse.ok(new SessionVO(security.isOwner(auth), security.loginEnabled(), csrf.getToken()));
    }
}
