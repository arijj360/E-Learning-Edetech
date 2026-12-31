package tn.esprit.spring.examcontentservice.metrics;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.spring.examcontentservice.consumer.TopicConsumer;
import tn.esprit.spring.examcontentservice.dto.TopicRequest;
import tn.esprit.spring.examcontentservice.entity.CEFRLevel;
import tn.esprit.spring.examcontentservice.entity.ExamFormat;
import tn.esprit.spring.examcontentservice.exception.ResourceNotFoundException;
import tn.esprit.spring.examcontentservice.service.GridService;
import tn.esprit.spring.examcontentservice.service.TopicService;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Profil "keycloak" : /actuator/prometheus doit rester lisible sans token. */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability
@ActiveProfiles({"test", "keycloak"})
class ExamContentMetricsTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TopicService topicService;

    @Autowired
    private GridService gridService;

    @Autowired
    private TopicConsumer topicConsumer;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @Test
    void businessMetricsAreExposedWithBoundedTags() throws Exception {
        topicService.create(new TopicRequest("T", "P", CEFRLevel.B2, "en", ExamFormat.MONOLOGUE, 5));
        topicConsumer.receiveMessage("test");
        for (String language : List.of("EN", "en", "En")) {
            topicService.drawTopic(CEFRLevel.B2, language);
        }
        for (String language : List.of("xx1", "xx2")) {
            assertThatThrownBy(() -> topicService.drawTopic(CEFRLevel.C2, language))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
        assertThatThrownBy(() -> gridService.findByLevelAndLanguage(CEFRLevel.C1, "en"))
                .isInstanceOf(ResourceNotFoundException.class);

        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        String body = mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<String> lines = Arrays.stream(body.split("\n")).filter(l -> l.startsWith("examcontent_")).toList();

        assertValue(lines, "examcontent_topics_drawn_total", "3.0", "language=\"en\"", "level=\"B2\"");
        assertValue(lines, "examcontent_topics_not_found_total", "2.0", "language=\"other\"", "level=\"C2\"");
        assertValue(lines, "examcontent_grids_requested_total", "1.0", "level=\"C1\"");
        assertValue(lines, "examcontent_topics_creations_total", "1.0");
        assertValue(lines, "examcontent_rabbitmq_messages_total", "1.0", "direction=\"sent\"");
        assertValue(lines, "examcontent_rabbitmq_messages_total", "1.0", "direction=\"received\"");
        assertValue(lines, "examcontent_topics_count", "1.0");
        assertThat(body).doesNotContain("xx1").contains("http_server_requests_seconds");
    }

    private static void assertValue(List<String> lines, String metric, String value, String... tags) {
        assertThat(lines).as(metric).anyMatch(line -> line.startsWith(metric + "{")
                && line.endsWith(" " + value)
                && Arrays.stream(tags).allMatch(line::contains));
    }
}
