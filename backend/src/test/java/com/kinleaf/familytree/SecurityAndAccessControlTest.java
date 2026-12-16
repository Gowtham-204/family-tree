package com.kinleaf.familytree;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kinleaf.familytree.model.*;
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

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndAccessControlTest {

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
    void unauthenticatedRequestsAreBlocked() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/trees")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/trees/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/trees/1/people")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/invites/accept").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"aaaaaaaaaaaaaaaaaaaaaaaa\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void csrfProtectionRejectsMutationsWithoutToken() throws Exception {
        Cookie[] ownerCookies = registerAndGetCookies("Alice Owner", "alice@example.com", "StrongPass#2026");

        mockMvc.perform(post("/api/trees")
                        .cookie(ownerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice Tree\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/trees")
                        .with(csrf())
                        .cookie(ownerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice Tree\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void idorCrossFamilyReadWriteDeletePhotoAndSettingsAreBlocked() throws Exception {
        Cookie[] aliceCookies = registerAndGetCookies("Alice Owner", "alice2@example.com", "StrongPass#2026");
        Cookie[] malloryCookies = registerAndGetCookies("Mallory Outsider", "mallory@example.com", "StrongPass#2026");

        long aliceTreeId = createTree(aliceCookies, "Sharma Family");
        long alicePersonId = createPerson(aliceCookies, aliceTreeId, "Grandpa Rao", "MALE");
        uploadPngPhoto(aliceCookies, aliceTreeId, alicePersonId);

        // Mallory creates her own separate tree
        createTree(malloryCookies, "Mallory Family");

        // Mallory attempts IDOR on every endpoint of Alice's tree
        mockMvc.perform(get("/api/trees/" + aliceTreeId).cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/trees/" + aliceTreeId).with(csrf()).cookie(malloryCookies)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Hacked\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/trees/" + aliceTreeId).with(csrf()).cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/people").cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/trees/" + aliceTreeId + "/people").with(csrf()).cookie(malloryCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Intruder\",\"gender\":\"OTHER\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/trees/" + aliceTreeId + "/people/" + alicePersonId).with(csrf()).cookie(malloryCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Tampered\",\"gender\":\"MALE\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/trees/" + aliceTreeId + "/people/" + alicePersonId).with(csrf()).cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/people/" + alicePersonId + "/photo").cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/members").cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/invites").cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/proposals").cookie(malloryCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + aliceTreeId + "/audit-logs").cookie(malloryCookies))
                .andExpect(status().isForbidden());
    }

    @Test
    void viewerAndEditorRolePermissionsAreStrictlyEnforced() throws Exception {
        Cookie[] ownerCookies = registerAndGetCookies("Owner User", "owner3@example.com", "StrongPass#2026");
        Cookie[] viewerCookies = registerAndGetCookies("Viewer User", "viewer3@example.com", "StrongPass#2026");
        Cookie[] editorCookies = registerAndGetCookies("Editor User", "editor3@example.com", "StrongPass#2026");

        long treeId = createTree(ownerCookies, "Patel Tree");
        long ownerPersonId = createPerson(ownerCookies, treeId, "Dada Patel", "MALE");

        // Invite viewer and editor
        String viewerToken = createInviteAndExtractToken(ownerCookies, treeId, "VIEWER");
        String editorToken = createInviteAndExtractToken(ownerCookies, treeId, "EDITOR");

        acceptInvite(viewerCookies, viewerToken);
        acceptInvite(editorCookies, editorToken);

        // Viewer can read, cannot write
        mockMvc.perform(get("/api/trees/" + treeId).cookie(viewerCookies)).andExpect(status().isOk());
        mockMvc.perform(post("/api/trees/" + treeId + "/people").with(csrf()).cookie(viewerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Blocked\",\"gender\":\"MALE\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/trees/" + treeId + "/people/" + ownerPersonId).with(csrf()).cookie(viewerCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Blocked\",\"gender\":\"MALE\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + treeId + "/members").cookie(viewerCookies))
                .andExpect(status().isForbidden());

        // Editor can add a new person and directly edit their own created person
        long editorPersonId = createPerson(editorCookies, treeId, "Rohan Patel", "MALE");
        MvcResult ownEdit = mockMvc.perform(put("/api/trees/" + treeId + "/people/" + editorPersonId)
                        .with(csrf()).cookie(editorCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Rohan K. Patel\",\"gender\":\"MALE\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(objectMapper.readTree(ownEdit.getResponse().getContentAsString()).get("pendingApproval").asBoolean()).isFalse();

        // Editor editing Owner's existing person creates a pending approval rather than mutating directly
        MvcResult proposalEdit = mockMvc.perform(put("/api/trees/" + treeId + "/people/" + ownerPersonId)
                        .with(csrf()).cookie(editorCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalName\":\"Dada Patel Sr.\",\"gender\":\"MALE\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode propJson = objectMapper.readTree(proposalEdit.getResponse().getContentAsString());
        assertThat(propJson.get("pendingApproval").asBoolean()).isTrue();
        assertThat(propJson.get("person").get("originalName").asText()).isEqualTo("Dada Patel");

        // Editor cannot delete Owner's person or manage invites/members
        mockMvc.perform(delete("/api/trees/" + treeId + "/people/" + ownerPersonId).with(csrf()).cookie(editorCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/trees/" + treeId + "/members").cookie(editorCookies))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/trees/" + treeId + "/invites").with(csrf()).cookie(editorCookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"VIEWER\",\"expiresInHours\":24}"))
                .andExpect(status().isForbidden());
    }

    private Cookie[] registerAndGetCookies(String fullName, String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", fullName,
                                "email", email,
                                "password", password,
                                "preferredLanguage", "en"))))
                .andExpect(status().isCreated())
                .andReturn();
        Cookie access = res.getResponse().getCookie(CookieService.ACCESS_COOKIE);
        assertThat(access).isNotNull();
        return new Cookie[]{access};
    }

    private long createTree(Cookie[] cookies, String name) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/trees").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createPerson(Cookie[] cookies, long treeId, String name, String gender) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/trees/" + treeId + "/people").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("originalName", name, "gender", gender))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private void uploadPngPhoto(Cookie[] cookies, long treeId, long personId) throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        MockMultipartFile file = new MockMultipartFile("file", "avatar.png", "image/png", baos.toByteArray());
        mockMvc.perform(multipart("/api/trees/" + treeId + "/people/" + personId + "/photo")
                        .file(file).with(csrf()).cookie(cookies))
                .andExpect(status().isOk());
    }

    private String createInviteAndExtractToken(Cookie[] cookies, long treeId, String role) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/trees/" + treeId + "/invites").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("role", role, "expiresInHours", 24))))
                .andExpect(status().isCreated())
                .andReturn();
        String url = objectMapper.readTree(res.getResponse().getContentAsString()).get("inviteUrl").asText();
        return url.substring(url.lastIndexOf('/') + 1);
    }

    private void acceptInvite(Cookie[] cookies, String token) throws Exception {
        mockMvc.perform(post("/api/invites/accept").with(csrf()).cookie(cookies)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", token))))
                .andExpect(status().isOk());
    }
}
