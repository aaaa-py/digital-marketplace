package com.example.digitalmarketplace;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "marketplace.demo=false")
@AutoConfigureMockMvc
class CatalogApiTest {
    private static final String PRODUCT = """
            {"name":"Sketch","description":"Icon pack","price":120,"version":"2.0","category":"Design"}
            """;
    private static final String FILE = """
            {"fileName":"icons.zip","fileType":"application/zip","fileUrl":"https://example.org/icons.zip"}
            """;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void catalogLifecycleHidesLinks() throws Exception {
        var response = mvc.perform(post("/api/products").contentType(APPLICATION_JSON).content(PRODUCT))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = mapper.readTree(response.getContentAsByteArray()).get("id").asLong();
        String path = "/api/products/" + id;
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Sketch"));
        mvc.perform(get("/api/products")).andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(put(path).contentType(APPLICATION_JSON).content(PRODUCT.replace("120", "199.50")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.price").value(199.50));
        mvc.perform(post(path + "/files").contentType(APPLICATION_JSON).content(FILE))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.fileUrl").doesNotExist());
        mvc.perform(get(path + "/files")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileName").value("icons.zip"))
                .andExpect(jsonPath("$[0].fileUrl").doesNotExist());
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(get(path + "/files")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsBadInputs() throws Exception {
        for (String request : new String[]{"{", "{}", PRODUCT.replace("120", "0"),
                PRODUCT.replace("120", "12.345"), PRODUCT.replace("Sketch", " ")}) {
            mvc.perform(post("/api/products").contentType(APPLICATION_JSON).content(request))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").isNotEmpty());
        }
        mvc.perform(post("/api/products/1/files").contentType(APPLICATION_JSON)
                .content(FILE.replace("https", "ftp"))).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/products/x")).andExpect(status().isBadRequest());
    }

    @Test
    void exposesOpenApiAndSwagger() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.openapi").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
