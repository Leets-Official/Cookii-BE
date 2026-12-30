package com.cookii;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class CommonSetupTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void successResponseFormat() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.isSuccess").value(true))
				.andExpect(jsonPath("$.success").doesNotExist())
				.andExpect(jsonPath("$.code").value("COOKII_200"))
				.andExpect(jsonPath("$.data.status").value("UP"));
	}

	@Test
	void unknownPathResponseFormat() throws Exception {
		mockMvc.perform(get("/api/unknown"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.isSuccess").value(false))
				.andExpect(jsonPath("$.code").value("COMM_404"));
	}

	@Test
	void methodNotAllowedResponseFormat() throws Exception {
		mockMvc.perform(post("/api/health"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("COMM_405"));
	}

	@Test
	void swaggerDocsAvailable() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("Cookii API"));
		mockMvc.perform(get("/swagger-ui/index.html"))
				.andExpect(status().isOk());
	}
}
