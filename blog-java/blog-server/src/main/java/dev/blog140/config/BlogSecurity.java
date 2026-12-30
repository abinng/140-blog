package dev.blog140.config;

import dev.blog140.common.ApiResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@Configuration(proxyBeanMethods = false)
public class BlogSecurity {
    private final String adminUrl, callbackUrl;
    private final ObjectMapper json;
    private final String owner, clientId, secret;
    private final boolean enabled;

    public BlogSecurity(ObjectMapper json, @Value("${BLOG_OWNER_GITHUB_ID:}") String owner,
                        @Value("${GITHUB_CLIENT_ID:}") String clientId,
                        @Value("${GITHUB_CLIENT_SECRET:}") String secret,
                        @Value("${BLOG_PUBLIC_URL:}") String publicUrl) {
        // Use the operator's configured origin, never the incoming Host header.
        String origin = publicUrl.strip().replaceFirst("/+$", "");
        adminUrl = (origin.isEmpty() ? "http://localhost:5173" : origin) + "/admin";
        callbackUrl = (origin.isEmpty() ? "http://localhost:8080" : origin) + "/login/oauth2/code/github";
        this.json = json;
        this.owner = owner;
        this.clientId = clientId;
        this.secret = secret;
        enabled = owner.matches("[1-9][0-9]*") && !clientId.isBlank() && !secret.isBlank();
    }

    public boolean isOwner(Authentication auth) {
        return enabled && auth instanceof OAuth2AuthenticationToken token && auth.isAuthenticated()
                && "github".equals(token.getAuthorizedClientRegistrationId())
                && owner.equals(String.valueOf((Object) token.getPrincipal().getAttribute("id")));
    }

    public boolean loginEnabled() { return enabled; }

    @Bean
    SecurityFilterChain security(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(rules -> rules
                .requestMatchers("/api/v1/admin/**").access((auth, context) ->
                        new AuthorizationDecision(isOwner(auth.get())))
                .requestMatchers(HttpMethod.GET, "/api/v1/**", "/error").permitAll()
                .anyRequest().denyAll())
            .requestCache(cache -> cache.disable())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, ex) -> reject(response, 401, "请先使用 GitHub 登录"))
                .accessDeniedHandler((request, response, ex) -> reject(response, 403, "没有权限或会话已过期")))
            .logout(logout -> logout.logoutUrl("/api/v1/logout")
                .logoutSuccessHandler((request, response, auth) -> response.setStatus(204)));
        if (enabled) {
            var github = CommonOAuth2Provider.GITHUB.getBuilder("github")
                    .clientId(clientId).clientSecret(secret).scope("read:user")
                    .redirectUri(callbackUrl).build();
            var users = new DefaultOAuth2UserService();
            http.oauth2Login(login -> login
                    .clientRegistrationRepository(new InMemoryClientRegistrationRepository(github))
                    .userInfoEndpoint(info -> info.userService(request -> {
                        var user = users.loadUser(request);
                        if (!owner.equals(String.valueOf((Object) user.getAttribute("id")))) {
                            throw new OAuth2AuthenticationException("not_owner");
                        }
                        return user;
                    }))
                    .defaultSuccessUrl(adminUrl, true)
                    .failureUrl(adminUrl + "?login=failed"));
        }
        return http.build();
    }

    private void reject(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        json.writeValue(response.getOutputStream(), ApiResponse.error(code, message));
    }
}
