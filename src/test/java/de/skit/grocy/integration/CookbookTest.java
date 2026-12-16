package de.skit.grocy.integration;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@TestPropertySource(properties = "app.cookbook.path=src/test/resources/cookbook.json")
class CookbookTest extends IntegrationTestBase {
    @Test
    void grantsAndRevocationApplyToAllRecipeReadsAndShopping() throws Exception {
        String token = registerAndLogin("reader@grocy.test");
        String reader = "Bearer " + token;
        String admin = "Bearer " + registerAndLogin("admin@grocy.test");
        String household = defaultHouseholdId(token).toString();
        String recipes = "/api/households/" + household + "/recipes";
        String books = mockMvc.perform(get("/api/collections/admin").header("Authorization", admin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String access = "/api/collections/" + objectMapper.readTree(books).get(0).get("id").asText() + "/access";
        String address = "{\"email\":\"READER@grocy.test\",\"allow\":true}";
        mockMvc.perform(put(access).header("Authorization", reader).contentType("application/json").content(address))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(recipes).header("Authorization", reader)).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(put(access).header("Authorization", admin).contentType("application/json").content(address))
                .andExpect(status().isOk());
        String result = mockMvc.perform(get(recipes).header("Authorization", reader))
                .andExpect(jsonPath("$[0].ingredients[0].name").value("Mehl"))
                .andExpect(jsonPath("$[0].steps[0].instruction").value("Kneten"))
                .andReturn().getResponse().getContentAsString();
        String detail = recipes + "/" + objectMapper.readTree(result).get(0).get("id").asText();
        mockMvc.perform(get(detail).header("Authorization", reader)).andExpect(status().isOk());
        String body = "{\"servings\":2,\"listId\":\"" + createList(token, household, "Test") + "\"}";
        mockMvc.perform(post(detail + "/add-to-list").header("Authorization", reader)
                .contentType("application/json").content(body)).andExpect(jsonPath("$.added").value(1));
        mockMvc.perform(put(access).header("Authorization", admin).contentType("application/json").content(address.replace("true", "false")))
                .andExpect(status().isOk());
        mockMvc.perform(get(detail).header("Authorization", reader)).andExpect(status().isNotFound());
        mockMvc.perform(post(detail + "/add-to-list").header("Authorization", reader)
                .contentType("application/json").content(body)).andExpect(status().isNotFound());
    }
    @Test
    void personalFoldersArePrivateAndHouseholdCopiesIndependent() throws Exception {
        String token = registerAndLogin("owner@grocy.test");
        String owner = "Bearer " + token;
        String other = "Bearer " + registerAndLogin("other@grocy.test");
        String home = defaultHouseholdId(token).toString();
        String id = objectMapper.readTree(mockMvc.perform(post("/api/collections").header("Authorization", owner)
                .contentType("application/json").content("{\"name\":\"Privat\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).asText();
        String url = "/api/collections/" + id;
        String folder = "{\"name\":\"Backen/Torten\"}";
        mockMvc.perform(post(url + "/folders").header("Authorization", other)
                .contentType("application/json").content(folder)).andExpect(status().isForbidden());
        mockMvc.perform(post(url + "/folders").header("Authorization", owner)
                .contentType("application/json").content(folder)).andExpect(status().isOk());
        mockMvc.perform(get("/api/collections").header("Authorization", other)).andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/collections").header("Authorization", owner))
                .andExpect(jsonPath("$[0].folders.length()").value(2));
        String recipe = objectMapper.readTree(mockMvc.perform(post(url + "/recipes").param("folder","Backen/Torten")
                .header("Authorization", owner).contentType("application/json")
                .content("{\"title\":\"Torte\",\"baseServings\":4,\"ingredients\":[],\"steps\":[]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).asText();
        mockMvc.perform(post("/api/collections/copy/" + home + "/" + recipe).header("Authorization", owner)
                .contentType("application/json").content("{}")).andExpect(status().isOk());
        String path = "/api/households/" + home + "/recipes";
        mockMvc.perform(delete(path + "/" + recipe).header("Authorization", owner)).andExpect(status().isOk());
        mockMvc.perform(get(path).header("Authorization", owner)).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Torte")).andExpect(jsonPath("$[0].collectionId").doesNotExist());
    }
}
