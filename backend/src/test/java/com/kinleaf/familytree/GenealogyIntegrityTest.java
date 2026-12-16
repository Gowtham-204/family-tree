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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GenealogyIntegrityTest {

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
    void rejectsSelfLinksCircularAncestryDuplicatesAndThreeParents() throws Exception {
        MvcResult reg = mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Tree Tester",
                                "email", "graph@example.com",
                                "password", "StrongPass#2026"))))
                .andExpect(status().isCreated())
                .andReturn();
        Cookie[] cookies = new Cookie[]{reg.getResponse().getCookie(CookieService.ACCESS_COOKIE)};

        long treeId = objectMapper.readTree(mockMvc.perform(post("/api/trees").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Graph Tree\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();

        long grandparent = createPerson(cookies, treeId, "Grandparent", "MALE");
        long parent = createPerson(cookies, treeId, "Parent", "MALE");
        long child = createPerson(cookies, treeId, "Child", "FEMALE");
        long parent2 = createPerson(cookies, treeId, "Mother", "FEMALE");
        long extraParent = createPerson(cookies, treeId, "Extra", "MALE");

        // Self-relationship rejected
        mockMvc.perform(post("/api/trees/" + treeId + "/relationships").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "anchorPersonId", parent, "targetPersonId", parent, "relationRole", "FATHER"))))
                .andExpect(status().isBadRequest());

        // Valid chain: grandparent -> parent -> child
        link(cookies, treeId, grandparent, parent, "SON").andExpect(status().isCreated());
        link(cookies, treeId, parent, child, "DAUGHTER").andExpect(status().isCreated());

        // Duplicate rejected
        link(cookies, treeId, parent, child, "DAUGHTER").andExpect(status().isConflict());

        // 3-step circular ancestry (child as father of grandparent) rejected
        link(cookies, treeId, grandparent, child, "FATHER").andExpect(status().isBadRequest());

        // 2-step reversal (child as mother of parent) rejected
        link(cookies, treeId, parent, child, "MOTHER").andExpect(status().isBadRequest());

        // Spouse between ancestor and descendant rejected
        link(cookies, treeId, grandparent, child, "SPOUSE").andExpect(status().isBadRequest());

        // Max 2 parents enforced
        link(cookies, treeId, child, parent2, "MOTHER").andExpect(status().isCreated());
        link(cookies, treeId, child, extraParent, "FATHER").andExpect(status().isBadRequest());
    }

    private long createPerson(Cookie[] cookies, long treeId, String name, String gender) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/trees/" + treeId + "/people").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("originalName", name, "gender", gender))))
                .andExpect(status().isCreated()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private org.springframework.test.web.servlet.ResultActions link(Cookie[] cookies, long treeId, long anchor, long target, String role) throws Exception {
        return mockMvc.perform(post("/api/trees/" + treeId + "/relationships").with(csrf()).cookie(cookies)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                        "anchorPersonId", anchor,
                        "targetPersonId", target,
                        "relationRole", role))));
    }
}
