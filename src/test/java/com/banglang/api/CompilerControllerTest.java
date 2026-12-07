package com.banglang.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CompilerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void compileEndpointReturnsAllPhases() throws Exception {
        String json = "{\"source\": \"purno a = 10; mudron(a);\"}";
        mockMvc.perform(post("/api/compile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.tokens").isArray())
                .andExpect(jsonPath("$.ast.kind").value("Program"))
                .andExpect(jsonPath("$.symbolTable[0].name").value("a"))
                .andExpect(jsonPath("$.intermediateCode[0]").value("a = 10"))
                .andExpect(jsonPath("$.executionOutput[0]").value("10"));
    }
}
