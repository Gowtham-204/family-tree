package com.kinleaf.familytree;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.model.InviteToken;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InviteAndApprovalFlowTest {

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
    void inviteLifecycleHashedStorageRegenerationRevocationAndApprovalFlow() throws Exception {
        Cookie[] ownerCookies = register("Owner A", "ownera@example.com");
        Cookie[] relativeCookies = register("Relative B", "relativeb@example.com");

        long treeId = objectMapper.readTree(mockMvc.perform(post("/api/trees").with(csrf()).cookie(ownerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Collab Tree\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long personId = objectMapper.readTree(mockMvc.perform(post("/api/trees/" + treeId + "/people").with(csrf()).cookie(ownerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Meena\",\"gender\":\"FEMALE\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        // Create invite
        MvcResult invRes = mockMvc.perform(post("/api/trees/" + treeId + "/invites").with(csrf()).cookie(ownerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"EDITOR\",\"expiresInHours\":24,\"label\":\"Cousins\"}"))
                .andExpect(status().isCreated()).andReturn();
        JsonNode invJson = objectMapper.readTree(invRes.getResponse().getContentAsString());
        long inviteId = invJson.get("id").asLong();
        String firstToken = invJson.get("inviteUrl").asText().substring(invJson.get("inviteUrl").asText().lastIndexOf('/') + 1);

        // Token is stored hashed, never raw
        List<InviteToken> stored = inviteTokenRepository.findAll();
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getTokenHash()).hasSize(64);
        assertThat(stored.get(0).getTokenHash()).isNotEqualTo(firstToken);

        // Regenerate invite -> old token must stop working, new token succeeds
        MvcResult regenRes = mockMvc.perform(post("/api/trees/" + treeId + "/invites/" + inviteId + "/regenerate")
                        .with(csrf()).cookie(ownerCookies))
                .andExpect(status().isOk()).andReturn();
        String regenUrl = objectMapper.readTree(regenRes.getResponse().getContentAsString()).get("inviteUrl").asText();
        String secondToken = regenUrl.substring(regenUrl.lastIndexOf('/') + 1);

        mockMvc.perform(post("/api/invites/accept").with(csrf()).cookie(relativeCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", firstToken))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/invites/accept").with(csrf()).cookie(relativeCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", secondToken))))
                .andExpect(status().isOk());

        // Editor proposes edit to Owner's person -> Owner approves it
        MvcResult propRes = mockMvc.perform(put("/api/trees/" + treeId + "/people/" + personId).with(csrf()).cookie(relativeCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Meena Devi\",\"gender\":\"FEMALE\",\"localizedNames\":{\"hi\":\"मीना देवी\"}}"))
                .andExpect(status().isOk()).andReturn();
        long proposalId = objectMapper.readTree(propRes.getResponse().getContentAsString()).get("proposal").get("id").asLong();

        mockMvc.perform(post("/api/trees/" + treeId + "/proposals/" + proposalId + "/approve")
                        .with(csrf()).cookie(ownerCookies))
                .andExpect(status().isOk());

        // Verify person updated
        MvcResult treeRes = mockMvc.perform(get("/api/trees/" + treeId).cookie(ownerCookies))
                .andExpect(status().isOk()).andReturn();
        JsonNode people = objectMapper.readTree(treeRes.getResponse().getContentAsString()).get("people");
        assertThat(people.get(0).get("originalName").asText()).isEqualTo("Meena Devi");
        assertThat(people.get(0).get("localizedNames").get("hi").asText()).isEqualTo("मीना देवी");

        // Owner removes member -> member loses access immediately
        MvcResult membersRes = mockMvc.perform(get("/api/trees/" + treeId + "/members").cookie(ownerCookies))
                .andExpect(status().isOk()).andReturn();
        JsonNode members = objectMapper.readTree(membersRes.getResponse().getContentAsString());
        long relativeMemberId = -1;
        for (JsonNode m : members) {
            if ("relativeb@example.com".equals(m.get("email").asText())) {
                relativeMemberId = m.get("memberId").asLong();
            }
        }
        assertThat(relativeMemberId).isPositive();

        mockMvc.perform(delete("/api/trees/" + treeId + "/members/" + relativeMemberId).with(csrf()).cookie(ownerCookies))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/trees/" + treeId).cookie(relativeCookies))
                .andExpect(status().isForbidden());
    }

    private Cookie[] register(String name, String email) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", name, "email", email, "password", "StrongPass#2026"))))
                .andExpect(status().isCreated()).andReturn();
        return new Cookie[]{res.getResponse().getCookie(CookieService.ACCESS_COOKIE)};
    }
}
