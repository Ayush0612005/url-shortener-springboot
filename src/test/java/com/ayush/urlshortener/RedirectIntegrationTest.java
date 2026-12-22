package com.ayush.urlshortener;

import com.ayush.urlshortener.entity.Url;
import com.ayush.urlshortener.entity.User;
import com.ayush.urlshortener.repository.UrlRepository;
import com.ayush.urlshortener.repository.UserRepository;
import com.ayush.urlshortener.security.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Needs MySQL and Redis. Redirects are requested without a token, like a real visitor.
@SpringBootTest
@AutoConfigureMockMvc
class RedirectIntegrationTest {

    private static final String TARGET = "https://example.com/page";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UrlRepository urlRepository;

    @Autowired
    private JwtService jwtService;

    private String token;
    private String shortCode;
    private Long id;

    @BeforeEach
    void createLink() throws Exception {
        User user = userRepository.save(User.builder()
                .name("Test")
                .email(UUID.randomUUID() + "@example.com")
                .password("not-used")
                .build());
        token = "Bearer " + jwtService.generateToken(user);

        String body = mvc.perform(post("/api/urls")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\": \"" + TARGET + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        shortCode = JsonPath.read(body, "$.shortCode");
        id = urlRepository.findByShortCode(shortCode).orElseThrow().getId();
    }

    @Test
    void everyRedirectIsCounted() throws Exception {
        for (int i = 0; i < 3; i++) {
            openLink();
        }

        mvc.perform(get("/api/urls/{id}/analytics", id).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(3));
    }

    @Test
    void cachedLinkStopsWorkingWhenItExpires() throws Exception {
        openLink();

        Url url = urlRepository.findByShortCode(shortCode).orElseThrow();
        url.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        urlRepository.save(url);

        mvc.perform(get("/{code}", shortCode)).andExpect(status().isNotFound());
    }

    @Test
    void cachedLinkStopsWorkingWhenItIsDeleted() throws Exception {
        openLink();

        mvc.perform(delete("/api/urls/{id}", id).header("Authorization", token))
                .andExpect(status().isNoContent());

        mvc.perform(get("/{code}", shortCode)).andExpect(status().isNotFound());
    }

    @Test
    void managingLinksStillNeedsALogin() throws Exception {
        mvc.perform(get("/api/urls/my-urls")).andExpect(status().is4xxClientError());
    }

    // Codes are case-sensitive, so ids 10 ("A") and 36 ("a") must not clash
    @Test
    void codesThatDifferOnlyInCaseAreSeparateLinks() throws Exception {
        for (int i = 0; i < 60; i++) {
            String target = TARGET + "/" + i;
            String body = mvc.perform(post("/api/urls")
                            .header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"originalUrl\": \"" + target + "\"}"))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            String code = JsonPath.read(body, "$.shortCode");
            mvc.perform(get("/{code}", code)).andExpect(redirectedUrl(target));
        }
    }

    private void openLink() throws Exception {
        mvc.perform(get("/{code}", shortCode))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl(TARGET));
    }
}
