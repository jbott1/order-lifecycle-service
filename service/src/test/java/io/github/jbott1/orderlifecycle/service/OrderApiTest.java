package io.github.jbott1.orderlifecycle.service;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The API is already written, so these pass once the state machine and OrderStore do. */
@DatabaseTest
class OrderApiTest {

    @Autowired
    MockMvc http;

    final String id = UUID.randomUUID().toString();

    @Test
    void theServiceIsHealthy() throws Exception {
        http.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void theApiIsDocumented() throws Exception {
        http.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/orders/{orderId}/events'].post").exists());
    }

    @Test
    void anOrderCanBeSubmittedFilledAndRead() throws Exception {
        send("/orders", "{\"orderId\": \"%s\", \"quantity\": 100}".formatted(id))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nextAction").value("WAIT"));
        send("/orders/" + id + "/events", "{\"eventId\": \"f1\", \"type\": \"FILLED\", \"quantity\": 100}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("APPLIED"));

        http.perform(get("/orders/" + id))
                .andExpect(jsonPath("$.status").value("FILLED"))
                .andExpect(jsonPath("$.nextAction").value("NONE"));
        http.perform(get("/orders/" + id + "/history")).andExpect(jsonPath("$[0].eventId").value("f1"));
    }

    @Test
    void aRepeatedOrderIdIsRefused() throws Exception {
        String order = "{\"orderId\": \"%s\", \"quantity\": 100}".formatted(id);
        send("/orders", order);
        problem(send("/orders", order), 409);
    }

    @Test
    void anUnknownOrderIsNotFound() throws Exception {
        problem(http.perform(get("/orders/" + id)), 404);
    }

    @Test
    void badRequestsAreRefused() throws Exception {
        problem(send("/orders", "{\"orderId\": \"\", \"quantity\": 100}"), 400);
        problem(send("/orders", "{\"orderId\": \"x\", \"quantity\": 0}"), 400);
        problem(send("/orders/" + id + "/events", "{\"eventId\": \"f1\", \"type\": \"FILLED\"}"), 400);
        problem(send("/orders/" + id + "/events", "{\"eventId\": \"f1\", \"type\": \"EXPLODED\"}"), 400);
    }

    private ResultActions send(String path, String json) throws Exception {
        return http.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private void problem(ResultActions result, int status) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status));
    }
}
