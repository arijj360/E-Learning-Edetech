package tn.esprit.spring.examcontentservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ExamContentApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private ResultActions post(String url, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putJson(String url, String body) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long idOf(ResultActions result) throws Exception {
        JsonNode node = json.readTree(result.andReturn().getResponse().getContentAsString());
        return node.get("id").asLong();
    }

    private static String topic(String title, String level, String lang, String format) {
        return """
                {"title":"%s","prompt":"Parlez de %s","level":"%s","language":"%s","format":"%s","preparationTimeMin":10}
                """.formatted(title, title, level, lang, format);
    }

    // ---------------- Sujets ----------------

    @Test
    void topicCrud() throws Exception {
        long id = idOf(post("/api/topics", topic("Le sport", "B1", "fr", "MONOLOGUE"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Le sport"))
                .andExpect(jsonPath("$.createdAt").exists()));

        mvc.perform(get("/api/topics/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("B1"));

        putJson("/api/topics/" + id, topic("Le sport collectif", "B2", "fr", "INTERACTION"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Le sport collectif"))
                .andExpect(jsonPath("$.format").value("INTERACTION"));

        mvc.perform(delete("/api/topics/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/topics/" + id)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message", containsString("introuvable")));
    }

    @Test
    void topicFiltersAndRandom() throws Exception {
        post("/api/topics", topic("A", "B1", "fr", "MONOLOGUE")).andExpect(status().isCreated());
        post("/api/topics", topic("B", "B1", "en", "ROLE_PLAY")).andExpect(status().isCreated());
        post("/api/topics", topic("C", "C1", "FR", "MONOLOGUE")).andExpect(status().isCreated());

        mvc.perform(get("/api/topics")).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(get("/api/topics").param("level", "B1")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/topics").param("language", "fr")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/topics").param("level", "B1").param("format", "ROLE_PLAY"))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].title").value("B"));

        mvc.perform(get("/api/topics/random").param("level", "C1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("C"));
        mvc.perform(get("/api/topics/random").param("level", "C2")).andExpect(status().isNotFound());
    }

    @Test
    void topicValidation() throws Exception {
        post("/api/topics", "{\"title\":\"\",\"language\":\"fr\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.prompt").exists())
                .andExpect(jsonPath("$.fieldErrors.level").exists());

        post("/api/topics", topic("X", "A1", "fr", "MONOLOGUE")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/topics").param("level", "Z9")).andExpect(status().isBadRequest());
    }

    // ---------------- Criteres ----------------

    @Test
    void criterionCrudAndDuplicate() throws Exception {
        long id = idOf(post("/api/criteria", "{\"name\":\"Fluidite\",\"description\":\"Debit\"}")
                .andExpect(status().isCreated()));
        post("/api/criteria", "{\"name\":\"fluidite\"}").andExpect(status().isConflict());

        putJson("/api/criteria/" + id, "{\"name\":\"Fluidite orale\",\"description\":\"Aisance\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Fluidite orale"));
        mvc.perform(get("/api/criteria")).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(delete("/api/criteria/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/criteria/" + id)).andExpect(status().isNotFound());
    }

    // ---------------- Grilles et descripteurs ----------------

    @Test
    void gridWithCriteriaAndDescriptors() throws Exception {
        long fluency = idOf(post("/api/criteria", "{\"name\":\"Fluidite\"}"));
        long grammar = idOf(post("/api/criteria", "{\"name\":\"Grammaire\"}"));

        long grid = idOf(post("/api/grids",
                "{\"name\":\"Grille B1\",\"level\":\"B1\",\"language\":\"fr\",\"criterionIds\":[" + fluency + "]}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.criteria", hasSize(1))));

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/api/grids/" + grid + "/criteria/" + grammar))
                .andExpect(status().isOk()).andExpect(jsonPath("$.criteria", hasSize(2)));

        long desc = idOf(post("/api/descriptors",
                "{\"text\":\"S'exprime avec aisance\",\"gridId\":" + grid + ",\"criterionId\":" + fluency + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.criterionName").value("Fluidite")));

        mvc.perform(get("/api/grids/" + grid))
                .andExpect(jsonPath("$.descriptors", hasSize(1)))
                .andExpect(jsonPath("$.descriptors[0].text").value("S'exprime avec aisance"));
        mvc.perform(get("/api/descriptors").param("gridId", String.valueOf(grid)))
                .andExpect(jsonPath("$", hasSize(1)));

        // Mise a jour sans criterionIds : les criteres ne changent pas
        putJson("/api/grids/" + grid, "{\"name\":\"Grille B1 v2\",\"level\":\"B1\",\"language\":\"fr\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.criteria", hasSize(2)));

        // Supprimer un critere utilise : retire de la grille, descripteur conserve sans critere
        mvc.perform(delete("/api/criteria/" + fluency)).andExpect(status().isNoContent());
        mvc.perform(get("/api/grids/" + grid))
                .andExpect(jsonPath("$.criteria", hasSize(1)))
                .andExpect(jsonPath("$.descriptors[0].criterionId").doesNotExist());

        putJson("/api/descriptors/" + desc, "{\"text\":\"Modifie\",\"gridId\":" + grid + "}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.text").value("Modifie"));
        mvc.perform(delete("/api/descriptors/" + desc)).andExpect(status().isNoContent());
        mvc.perform(get("/api/grids/" + grid)).andExpect(jsonPath("$.descriptors", hasSize(0)));

        // Supprimer la grille supprime aussi ses descripteurs
        post("/api/descriptors", "{\"text\":\"Autre\",\"gridId\":" + grid + "}").andExpect(status().isCreated());
        mvc.perform(delete("/api/grids/" + grid)).andExpect(status().isNoContent());
        mvc.perform(get("/api/descriptors")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/criteria/" + grammar)).andExpect(status().isOk());
    }

    // ---------------- Endpoints appeles par simulation-service (Feign) ----------------

    @Test
    void feignEndpointsReturnDtos() throws Exception {
        post("/api/topics", topic("Remote work", "B2", "en", "MONOLOGUE")).andExpect(status().isCreated());
        long criterion = idOf(post("/api/criteria", "{\"name\":\"Fluency\"}"));
        long grid = idOf(post("/api/grids",
                "{\"name\":\"G\",\"level\":\"B2\",\"language\":\"en\",\"criterionIds\":[" + criterion + "]}"));
        post("/api/descriptors", "{\"text\":\"T\",\"gridId\":" + grid + ",\"criterionId\":" + criterion + "}")
                .andExpect(status().isCreated());

        mvc.perform(get("/api/topics/random").param("level", "B2").param("lang", "EN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examFormat").value("MONOLOGUE"))
                .andExpect(jsonPath("$.createdAt").doesNotExist());
        // L'ancienne variante (language) garde son format de reponse
        mvc.perform(get("/api/topics/random").param("level", "B2").param("language", "en"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.format").value("MONOLOGUE"));
        mvc.perform(get("/api/topics/random").param("level", "C2").param("lang", "EN"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/grids/B2").param("lang", "EN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.niveau").value("B2"))
                .andExpect(jsonPath("$.langue").value("en"))
                .andExpect(jsonPath("$.criteria", hasSize(1)))
                .andExpect(jsonPath("$.descriptors[0].criterionId").value(criterion));
        mvc.perform(get("/api/grids/C1").param("lang", "EN")).andExpect(status().isNotFound());
        mvc.perform(get("/api/grids/" + grid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("G"));
    }

    @Test
    void unknownReferencesReturn404() throws Exception {
        post("/api/grids", "{\"name\":\"G\",\"level\":\"B2\",\"language\":\"en\",\"criterionIds\":[999]}")
                .andExpect(status().isNotFound());
        post("/api/descriptors", "{\"text\":\"T\",\"gridId\":999}").andExpect(status().isNotFound());
        mvc.perform(delete("/api/grids/999")).andExpect(status().isNotFound());
    }
}
