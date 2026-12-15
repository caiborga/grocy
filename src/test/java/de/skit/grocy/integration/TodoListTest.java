package de.skit.grocy.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TodoListTest extends IntegrationTestBase {
    @org.springframework.beans.factory.annotation.Autowired
    jakarta.persistence.EntityManager em;

    @Test
    void groupsPersistAndCanBeDissolvedWithoutDeletingTasks() throws Exception {
        String token = registerAndLogin("groups@example.org");
        String auth = "Bearer " + token;
        String home = createHousehold(token, "Home");
        String list = mockMvc.perform(post("/api/households/{id}/lists", home)
                .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Reise","todo":true}
                    """)).andReturn().getResponse().getContentAsString();
        String url = "/api/lists/" + JsonPath.<String>read(list, "$.id");
        var ids = new java.util.ArrayList<String>();
        for (String title : java.util.List.of("Koffer", "Tickets")) {
            String result = mockMvc.perform(post(url + "/items").header("Authorization", auth)
                    .contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"%s","todo":{"priority":"HIGH"}}
                        """.formatted(title))).andReturn().getResponse().getContentAsString();
            ids.add(JsonPath.read(result, "$.id"));
        }
        String endpoint = url + "/todo-groups";
        mockMvc.perform(patch(endpoint).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Packen","note":"Bis Freitag","itemIds":%s}
                    """.formatted(objectMapper.writeValueAsString(ids)))).andExpect(status().isOk());
        em.flush();
        em.clear();
        mockMvc.perform(get(url).header("Authorization", auth))
            .andExpect(jsonPath("$.groupNotes.Packen").value("Bis Freitag"));
        mockMvc.perform(get(url + "/items").header("Authorization", auth))
            .andExpect(jsonPath("$[0].todo.groupName").value("Packen"))
            .andExpect(jsonPath("$[1].todo.groupName").value("Packen"));
        mockMvc.perform(patch(endpoint).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Packen","remove":true}
                    """)).andExpect(status().isOk()).andExpect(jsonPath("$.Packen").doesNotExist());
        mockMvc.perform(get(url + "/items").header("Authorization", auth))
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].todo.groupName").doesNotExist())
            .andExpect(jsonPath("$[1].todo.priority").value("HIGH"));
    }

    @Test
    void checkingPreservesDetailsAndEditingCanClearThem() throws Exception {
        String token = registerAndLogin("todo@example.org");
        String household = createHousehold(token, "Home");
        String auth = "Bearer " + token;
        String list = mockMvc.perform(post("/api/households/{id}/lists", household)
                .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Umzug","todo":true}
                    """))
            .andExpect(status().isOk()).andExpect(jsonPath("$.todo").value(true))
            .andReturn().getResponse().getContentAsString();
        String url = "/api/lists/" + JsonPath.<String>read(list, "$.id") + "/items";
        String task = mockMvc.perform(post(url).header("Authorization", auth)
                .contentType(MediaType.APPLICATION_JSON).content("""
                    {"title":"Packen","todo":{"priority":"HIGH","groupName":" Bad ","dueAt":"2027-01-03T11:30"}}
                    """))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String item = url + "/" + JsonPath.<String>read(task, "$.id");
        mockMvc.perform(patch(item).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"checked":true}
                    """))
            .andExpect(status().isOk());
        mockMvc.perform(get(url).header("Authorization", auth))
            .andExpect(jsonPath("$[0].checked").value(true))
            .andExpect(jsonPath("$[0].todo.priority").value("HIGH"))
            .andExpect(jsonPath("$[0].todo.groupName").value("Bad"))
            .andExpect(jsonPath("$[0].todo.dueAt").value("2027-01-03T11:30:00"));
        mockMvc.perform(patch(item).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Packen","todo":{"priority":"LOW"}}
                    """))
            .andExpect(jsonPath("$.todo.priority").value("LOW"))
            .andExpect(jsonPath("$.todo.groupName").doesNotExist())
            .andExpect(jsonPath("$.todo.dueAt").doesNotExist());
    }
}
