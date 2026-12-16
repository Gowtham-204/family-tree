package com.kinleaf.familytree;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.repository.*;
import com.kinleaf.familytree.security.CookieService;
import com.kinleaf.familytree.security.RateLimitFilter;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUploadSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RateLimitFilter rateLimitFilter;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private EditProposalRepository editProposalRepository;
    @Autowired private InviteTokenRepository inviteTokenRepository;
    @Autowired private RelationshipRepository relationshipRepository;
    @Autowired private PersonRepository personRepository;
    @Autowired private TreeMemberRepository treeMemberRepository;
    @Autowired private FamilyTreeRepository familyTreeRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void cleanDb() {
        rateLimitFilter.resetBuckets();
        auditLogRepository.deleteAll();
        editProposalRepository.deleteAll();
        inviteTokenRepository.deleteAll();
        relationshipRepository.deleteAll();
        personRepository.deleteAll();
        treeMemberRepository.deleteAll();
        familyTreeRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void enforcesPasswordStrengthLockoutUniformForgotPasswordAndSafeImageUpload() throws Exception {
        // Weak password rejected
        mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Weak User",
                                "email", "weak@example.com",
                                "password", "123456"))))
                .andExpect(status().isBadRequest());

        // Register valid user and verify HttpOnly cookies
        MvcResult reg = mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Secure User",
                                "email", "secure@example.com",
                                "password", "StrongPass#2026"))))
                .andExpect(status().isCreated())
                .andReturn();
        Cookie accessCookie = reg.getResponse().getCookie(CookieService.ACCESS_COOKIE);
        Cookie refreshCookie = reg.getResponse().getCookie(CookieService.REFRESH_COOKIE);
        assertThat(accessCookie).isNotNull();
        assertThat(accessCookie.isHttpOnly()).isTrue();
        assertThat(refreshCookie).isNotNull();
        assertThat(refreshCookie.isHttpOnly()).isTrue();
        assertThat(reg.getResponse().getContentAsString()).doesNotContain(accessCookie.getValue());

        // Email enumeration protection on forgot-password
        MvcResult existingForgot = mockMvc.perform(post("/api/auth/forgot-password").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"secure@example.com\"}"))
                .andExpect(status().isOk()).andReturn();
        MvcResult missingForgot = mockMvc.perform(post("/api/auth/forgot-password").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\"}"))
                .andExpect(status().isOk()).andReturn();
        assertThat(existingForgot.getResponse().getContentAsString())
                .isEqualTo(missingForgot.getResponse().getContentAsString());

        // Reject disguised executable uploaded as image/png
        long treeId = objectMapper.readTree(mockMvc.perform(post("/api/trees").with(csrf()).cookie(accessCookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Upload Tree\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        long personId = objectMapper.readTree(mockMvc.perform(post("/api/trees/" + treeId + "/people").with(csrf()).cookie(accessCookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"originalName\":\"Tester\",\"gender\":\"OTHER\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile evilFile = new MockMultipartFile(
                "file", "shell.png", "image/png", "MZ<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/trees/" + treeId + "/people/" + personId + "/photo")
                        .file(evilFile).with(csrf()).cookie(accessCookie))
                .andExpect(status().isBadRequest());

        // Account lockout after 5 wrong login attempts
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"secure@example.com\",\"password\":\"WrongPass#999\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"secure@example.com\",\"password\":\"StrongPass#2026\"}"))
                .andExpect(status().isTooManyRequests());
    }
}
