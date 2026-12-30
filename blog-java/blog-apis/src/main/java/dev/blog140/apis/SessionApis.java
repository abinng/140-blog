package dev.blog140.apis;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.SessionVO;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;

public interface SessionApis {
    ApiResponse<SessionVO> session(Authentication auth, CsrfToken csrf);
}
