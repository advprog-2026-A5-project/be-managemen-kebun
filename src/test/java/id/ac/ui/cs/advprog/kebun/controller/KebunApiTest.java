package id.ac.ui.cs.advprog.kebun.controller;

import id.ac.ui.cs.advprog.kebun.exception.ConflictException;
import id.ac.ui.cs.advprog.kebun.exception.NotFoundException;
import id.ac.ui.cs.advprog.kebun.model.Kebun;
import id.ac.ui.cs.advprog.kebun.security.SecurityConfig;
import id.ac.ui.cs.advprog.kebun.service.KebunService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(properties = {
        "mysawit.security.jwt-secret=" + KebunApiTest.JWT_SECRET,
        "mysawit.security.internal-api-token=internal-token",
        "mysawit.security.admin-role=ADMIN"
})
@Import(SecurityConfig.class)
class KebunApiTest {

    static final String JWT_SECRET = "only-used-in-tests-only-used-in-tests";

    private static final String KEBUN_JSON = """
            {
              "name": "Kebun A", "code": "KB001", "luas": 2.5,
              "coordinates": [{"x": 0, "y": 0}, {"x": 0, "y": 1}, {"x": 1, "y": 1}, {"x": 1, "y": 0}]
            }
            """;

    private static final Kebun KEBUN = new Kebun("Kebun A", "KB001", 2.5, List.of(
            new Kebun.Point(0, 0), new Kebun.Point(0, 1), new Kebun.Point(1, 1), new Kebun.Point(1, 0)));

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private KebunService kebunService;

    @Test
    void adminCanCreateKebun() throws Exception {
        when(kebunService.create(KEBUN)).thenReturn(KEBUN);

        mockMvc.perform(post("/kebun").header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(KEBUN_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("KB001"))
                .andExpect(jsonPath("$.coordinates[2].x").value(1.0));
    }

    @Test
    void otherRolesCanReadButNotChangeKebun() throws Exception {
        when(kebunService.getByCode("KB001")).thenReturn(KEBUN);

        mockMvc.perform(get("/kebun/KB001").header("Authorization", tokenFor("MANDOR")))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/kebun/KB001").header("Authorization", tokenFor("MANDOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/kebun/KB001/mandor/assign").header("Authorization", tokenFor("SUPIR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mandorId\": \"7\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsMissingOrInvalidJwt() throws Exception {
        mockMvc.perform(get("/kebun")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/kebun").header("Authorization", "Bearer nonsense")).andExpect(status().isUnauthorized());
        verifyNoInteractions(kebunService);
    }

    @Test
    void searchFiltersAreOptional() throws Exception {
        when(kebunService.search("", "")).thenReturn(List.of(KEBUN));

        mockMvc.perform(get("/kebun").header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Kebun A"));
    }

    @Test
    void reassignPassesBothKebunCodes() throws Exception {
        mockMvc.perform(post("/kebun/KB001/supir/reassign").header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"supirId\": \"9\", \"replacementKebunCode\": \"KB002\"}"))
                .andExpect(status().isOk());

        verify(kebunService).reassignSupir("KB001", "9", "KB002");
    }

    @Test
    void invalidKebunExplainsWhatIsWrong() throws Exception {
        mockMvc.perform(post("/kebun").header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(KEBUN_JSON.replace("2.5", "-1")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Kebun luas must be greater than 0"));
    }

    @Test
    void mapsServiceErrorsToStatusCodes() throws Exception {
        when(kebunService.getByCode("X")).thenThrow(new NotFoundException("Kebun not found with code: X"));
        when(kebunService.create(any())).thenThrow(new ConflictException("Kebun coordinates overlap with kebun KB002"));
        doThrow(new ResourceAccessException("timeout")).when(kebunService).assignMandor("KB001", "7");

        mockMvc.perform(get("/kebun/X").header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/kebun").header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(KEBUN_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Kebun coordinates overlap with kebun KB002"));
        mockMvc.perform(post("/kebun/KB001/mandor/assign").header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"mandorId\": \"7\"}"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void internalEndpointsNeedTheServiceToken() throws Exception {
        when(kebunService.findByMandor(7L)).thenReturn(Optional.of(KEBUN));

        mockMvc.perform(get("/internal/mandors/7/kebun")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/mandors/7/kebun").header("X-Internal-Api-Token", "wrong"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/mandors/7/kebun").header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/internal/mandors/7/kebun").header("X-Internal-Api-Token", "internal-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kebunCode").value("KB001"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void unassignedSupirIsNotActive() throws Exception {
        when(kebunService.findBySupir(9L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/internal/supirs/9/kebun").header("X-Internal-Api-Token", "internal-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supirId").value(9))
                .andExpect(jsonPath("$.active").value(false));
    }

    private static String tokenFor(String role) {
        return "Bearer " + Jwts.builder()
                .subject("someone@mysawit.id")
                .claim("role", role)
                .signWith(Keys.hmacShaKeyFor(JWT_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
}
