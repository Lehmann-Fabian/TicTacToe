package com.example.tictactoe;

import com.example.tictactoe.engine.GameService;
import com.example.tictactoe.web.GameController;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TictactoeApplicationTests {

	@Test
	void startPageResourceExists() {
		ClassPathResource indexHtml = new ClassPathResource("static/index.html");
		assertTrue(indexHtml.exists());
	}

	@Test
	void startGameRedirectsWithGameId() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new GameController(new GameService())).build();
		mockMvc.perform(post("/game/start")
						.param("difficulty", "HARD")
						.param("playerSymbol", "X"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrlPattern("/game/tictactoe/*/"));
	}

	@Test
	void invalidGameIdRedirectsToStartWithErrorMessageCode() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new GameController(new GameService())).build();
		mockMvc.perform(get("/game/tictactoe/not-a-uuid/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/?error=invalid_game_id"));
	}

	@Test
	void unknownGameIdRedirectsToStartWithNotFoundCode() throws Exception {
		MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new GameController(new GameService())).build();
		mockMvc.perform(get("/game/tictactoe/11111111-1111-1111-1111-111111111111/"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/?error=game_not_found"));
	}

}
