package com.cookii.common.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.ServletWebRequest;

import com.cookii.common.exception.GeneralException;
import com.cookii.common.status.error.ErrorStatus;

// 임시 헤더로 현재 회원 ID를 받는 동작을 확인한다
@SpringBootTest
@AutoConfigureMockMvc
@Import(LoginUserIdTests.TestController.class)
class LoginUserIdTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void headerValueIsInjected() throws Exception {
		mockMvc.perform(get("/test/login-user-id").header("X-User-Id", "7"))
				.andExpect(status().isOk())
				.andExpect(content().string("7"));
	}

	@Test
	void missingOrInvalidHeaderReturnsUnauthorized() throws Exception {
		mockMvc.perform(get("/test/login-user-id"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("COMM_401"));
		mockMvc.perform(get("/test/login-user-id").header("X-User-Id", "abc"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void swaggerShowsHeaderInput() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(jsonPath("$.paths['/test/login-user-id'].get.parameters.length()").value(1))
				.andExpect(jsonPath("$.paths['/test/login-user-id'].get.parameters[0].name").value("X-User-Id"))
				.andExpect(jsonPath("$.paths['/test/login-user-id'].get.parameters[0].in").value("header"));
	}

	@Test
	void headerIsIgnoredInProd() {
		MockEnvironment environment = new MockEnvironment();
		environment.setActiveProfiles("prod");
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addHeader("X-User-Id", "7");

		assertThatThrownBy(() -> new LoginUserIdArgumentResolver(environment)
				.resolveArgument(null, null, new ServletWebRequest(request), null))
				.isInstanceOfSatisfying(GeneralException.class,
						e -> assertThat(e.getErrorStatus())
								.isEqualTo(ErrorStatus.UNAUTHORIZED));
	}

	@RestController
	static class TestController {

		@GetMapping("/test/login-user-id")
		String getLoginUserId(@LoginUserId Long userId) {
			return String.valueOf(userId);
		}
	}
}
