package dev.blog140.controller;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// MockMvc shares one rollback transaction across requests. Do not cache prior reads between them.
@SpringBootTest(properties={"mybatis-plus.configuration.local-cache-scope=STATEMENT",
        "BLOG_OWNER_GITHUB_ID=42","GITHUB_CLIENT_ID=test","GITHUB_CLIENT_SECRET=test",
        "spring.config.import=optional:${BLOG_TEST_CONFIG:classpath:unused-test.properties}"})
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named="BLOG_TEST_CONFIG", matches="file:.+")
class PublishingTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    static final String API = "/api/v1", POSTS = API + "/admin/posts";

    RequestPostProcessor github(int id) {
        var client = CommonOAuth2Provider.GITHUB.getBuilder("github").clientId("test").clientSecret("test").build();
        return oauth2Login().clientRegistration(client).attributes(a -> a.put("id",id));
    }

    @Test void access() throws Exception {
        mvc.perform(get("/oauth2/authorization/github")).andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("https://github.com/login/oauth/authorize?")));
        mvc.perform(get(POSTS)).andExpect(status().isUnauthorized());
        mvc.perform(get(POSTS).with(github(43))).andExpect(status().isForbidden());
        mvc.perform(post(POSTS).with(github(42))).andExpect(status().isForbidden());
        var session = mvc.perform(get(API+"/session").with(github(42))).andExpect(jsonPath("$.data.owner").value(true))
           .andExpect(jsonPath("$.data.csrfToken").isNotEmpty()).andReturn();
        var cookie = (org.springframework.mock.web.MockHttpSession) session.getRequest().getSession();
        var token = json.readTree(session.getResponse().getContentAsByteArray()).at("/data/csrfToken").asText();
        mvc.perform(post(API+"/logout").session(cookie).header("X-CSRF-TOKEN",token)).andExpect(status().isNoContent());
    }

    String create(String body) throws Exception {
        var result = mvc.perform(post(POSTS).with(github(42)).with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.data.state").value("DRAFT")).andReturn();
        return POSTS + "/" + json.readTree(result.getResponse().getContentAsByteArray()).at("/data/id").asLong();
    }

    @Test void note() throws Exception {
        String url = create("""
            {"kind":"NOTE","title":"第一篇","slug":"test-hidden-140","bodyMd":""}
            """);
        String detail = API + "/notes/test-hidden-140";
        mvc.perform(get(detail)).andExpect(status().isNotFound());
        mvc.perform(post(url+"/publish").with(github(42)).with(csrf())).andExpect(status().isBadRequest());
        mvc.perform(put(url).with(github(42)).with(csrf()).contentType("application/json").content("""
            {"title":"测试","category":"课程","summary":null,"tags":["集成测试"],"pinned":true,
             "entryDate":"2026-10-01","bodyMd":"**发布**"}
            """)).andExpect(status().isOk());
        mvc.perform(get(POSTS).with(github(42))).andExpect(status().isOk());
        mvc.perform(get(url).with(github(42))).andExpect(jsonPath("$.data.title").value("测试"));
        mvc.perform(post(url+"/publish").with(github(42)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(detail)).andExpect(status().isOk()).andExpect(jsonPath("$.data.category").value("课程"));
        mvc.perform(get(API+"/notes?tag=集成测试&month=2026-10")).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(delete(url).with(github(42)).with(csrf())).andExpect(status().isConflict());
        mvc.perform(post(url+"/withdraw").with(github(42)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(detail)).andExpect(status().isNotFound());
        mvc.perform(get(API+"/tags?kind=NOTE")).andExpect(jsonPath("$.data[?(@.name=='集成测试')]").isEmpty());
        mvc.perform(delete(url).with(github(42)).with(csrf())).andExpect(status().isNoContent());
    }

    @Test void memo() throws Exception {
        String url = create("""
            {"kind":"MEMO","bodyMd":"一段短文","tags":["测试随记"]}
            """);
        mvc.perform(post(url+"/publish").with(github(42)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(API+"/memos?tag=测试随记")).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(post(url+"/withdraw").with(github(42)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(API+"/memos?tag=测试随记")).andExpect(jsonPath("$.data.total").value(0));
    }
}
