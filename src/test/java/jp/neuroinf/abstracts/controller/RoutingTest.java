package jp.neuroinf.abstracts.controller;

import static jp.neuroinf.abstracts.support.TestData.login;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.RequestDispatcher;
import jp.neuroinf.abstracts.support.IntegrationTest;
import jp.neuroinf.abstracts.support.TestData;

/**
 * Paths of the single page application are answered with its index page, and API errors with a JSON body.
 */
@IntegrationTest
class RoutingTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private TestData testData;

  @ParameterizedTest
  @ValueSource(strings = {"/conferences", "/login", "/conference/TEST2026", "/conference/TEST2026/abstracts",
      "/dashboard/conference", "/dashboard/conference/uuid/abstracts", "/myabstracts", "/myabstracts/uuid/edit",
      "/abstracts/uuid", "/favouriteabstracts"})
  void applicationPathsServeTheIndexPage(String path) throws Exception {
    this.mockMvc.perform(get(path).accept(MediaType.TEXT_HTML))
        .andExpect(status().isOk())
        .andExpect(forwardedUrl("/index.html"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"/favicon.ico", "/api/unknown"})
  void filesAndApiPathsAreNotForwarded(String path) throws Exception {
    this.mockMvc.perform(get(path).accept(MediaType.TEXT_HTML))
        .andExpect(forwardedUrl(null));
  }

  @Test
  void apiPathsRequireALoginUnlessPublic() throws Exception {
    this.mockMvc.perform(get("/api/unknown"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.code").value(401))
        .andExpect(jsonPath("$.message").value("Login required"))
        .andExpect(jsonPath("$.path").value("/api/unknown"))
        .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_SAVED_REQUEST"));
    this.mockMvc.perform(get("/api/unknown").with(login(this.testData.account("user@example.com"))))
        .andExpect(status().isNotFound());
  }

  @Test
  void pagesHaveAContentSecurityPolicy() throws Exception {
    this.mockMvc.perform(get("/conferences").accept(MediaType.TEXT_HTML))
        .andExpect(header().string("Content-Security-Policy-Report-Only", startsWith("default-src 'self'; ")))
        .andExpect(header().doesNotExist("Content-Security-Policy"));
  }

  @Test
  void apiErrorsHaveAJsonBody() throws Exception {
    this.mockMvc.perform(get("/error")
        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/api/unknown")
        .accept(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value(404))
        .andExpect(jsonPath("$.message").value("Not Found"))
        .andExpect(jsonPath("$.path").value("/api/unknown"));
  }

  @Test
  void htmlErrorsServeTheIndexPage() throws Exception {
    this.mockMvc.perform(get("/error")
        .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404)
        .requestAttr(RequestDispatcher.ERROR_REQUEST_URI, "/unknown/page")
        .accept(MediaType.TEXT_HTML))
        .andExpect(forwardedUrl("/index.html"));
  }

}
