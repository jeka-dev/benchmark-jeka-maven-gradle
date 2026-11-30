package com.baeldung.sample.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import com.baeldung.sample.common.GlobalExceptionHandler;
import com.baeldung.sample.common.StatusChangeRequest;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationControllerTest {

    private static final String BASE_PATH = "/api/v1/notifications";

    private final JsonMapper json = JsonMapper.builder().build();

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new NotificationController(NotificationFixtures.newService()))
                .setControllerAdvice(new GlobalExceptionHandler(NotificationFixtures.CLOCK))
                .build();
    }

    private void create(int i) throws Exception {
        mvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(NotificationFixtures.validCreateRequest(i))))
                .andExpect(status().isCreated());
    }

    private String statusBody(String value) {
        return json.writeValueAsString(new StatusChangeRequest(value));
    }

    @Test
    void createReturnsCreatedResource() throws Exception {
        mvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(NotificationFixtures.validCreateRequest(1))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void createRejectsInvalidBody() throws Exception {
        mvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details").isNotEmpty());
    }

    @Test
    void getReturnsResource() throws Exception {
        create(1);
        mvc.perform(get(BASE_PATH + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void getUnknownReturnsNotFound() throws Exception {
        mvc.perform(get(BASE_PATH + "/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void updatePatchesResource() throws Exception {
        create(1);
        mvc.perform(patch(BASE_PATH + "/1").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(NotificationFixtures.fullUpdateRequest())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void changeStatusAppliesTransition() throws Exception {
        create(1);
        mvc.perform(put(BASE_PATH + "/1/status").contentType(MediaType.APPLICATION_JSON).content(statusBody("sent")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));
    }

    @Test
    void changeStatusRejectsForbiddenTransition() throws Exception {
        create(1);
        mvc.perform(put(BASE_PATH + "/1/status").contentType(MediaType.APPLICATION_JSON).content(statusBody("PENDING")))
                .andExpect(status().isConflict());
    }

    @Test
    void changeStatusRejectsUnknownStatus() throws Exception {
        create(1);
        mvc.perform(put(BASE_PATH + "/1/status").contentType(MediaType.APPLICATION_JSON).content(statusBody("bogus")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        create(1);
        mvc.perform(delete(BASE_PATH + "/1")).andExpect(status().isNoContent());
        mvc.perform(get(BASE_PATH + "/1")).andExpect(status().isNotFound());
    }

    @Test
    void searchSupportsPagingAndSorting() throws Exception {
        create(1);
        create(2);
        create(3);
        mvc.perform(get(BASE_PATH).param("size", "2").param("sort", "id").param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(3))
                .andExpect(jsonPath("$.totalElements").value(3));
        mvc.perform(get(BASE_PATH).param("status", "PENDING").param("q", "2"))
                .andExpect(status().isOk());
    }

    @Test
    void searchRejectsInvalidPaging() throws Exception {
        mvc.perform(get(BASE_PATH).param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statisticsReturnsCounts() throws Exception {
        create(1);
        mvc.perform(get(BASE_PATH + "/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

}
