package app.learning.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithMockUser;

import app.learning.IntegrationTest;

class SecurityIT extends IntegrationTest {

    @Test
    void pagesNeedSignIn() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/map/data")).andExpect(status().is3xxRedirection());
    }

    @Test
    void loginPageAndStaticFilesArePublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/vendor/htmx/htmx.min.js")).andExpect(status().isOk());
        mvc.perform(get("/css/app.css")).andExpect(status().isOk());
    }

    @Test
    void rightPasswordSignsIn() throws Exception {
        mvc.perform(formLogin().user("ap").password("test-password"))
                .andExpect(authenticated().withUsername("ap"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(formLogin().user("ap").password("nope"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void fiveWrongPasswordsLockSignIn() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(formLogin().user("ap").password("nope")).andExpect(unauthenticated());
        }
        mvc.perform(formLogin().user("ap").password("test-password"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?locked"));
    }

    @Test
    @WithMockUser(username = "ap")
    void postsNeedTheCsrfToken() throws Exception {
        mvc.perform(post("/courses/tools/lessons/1/toggle")).andExpect(status().isForbidden());
        mvc.perform(post("/courses/tools/lessons/1/toggle").with(csrf())).andExpect(status().is3xxRedirection());
    }

    @Test
    @WithMockUser(username = "ap")
    void securityHeadersAreSet() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", Matchers.containsString("script-src 'self'")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }
}
