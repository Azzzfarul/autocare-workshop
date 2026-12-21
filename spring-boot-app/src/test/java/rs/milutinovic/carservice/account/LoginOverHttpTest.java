package rs.milutinovic.carservice.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Logs in the way a browser does, against a real server. MockMvc cannot check these parts: the error page and the
 * H2 console are served outside the Spring MVC dispatcher it simulates. Uses its own database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:login-http-test;DB_CLOSE_DELAY=-1")
class LoginOverHttpTest {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    @LocalServerPort private int port;
    @Autowired private AccountService accountService;
    @Autowired private UserAccountRepository accountRepository;

    private final HttpClient browser = HttpClient.newBuilder()
            .cookieHandler(new CookieManager()).followRedirects(HttpClient.Redirect.NORMAL).build();

    @Test
    void customer_logsIn_landsOnPortal_andSeesAccessDeniedOnStaffPages() throws Exception {
        HttpResponse<String> portal = logIn("ahmad@example.com", "customer123");
        assertThat(portal.uri().getPath()).isEqualTo("/my");

        HttpResponse<String> denied = open("/inventory");
        assertThat(denied.statusCode()).isEqualTo(403);
        assertThat(denied.body()).contains("Access denied", "Back to home", "ahmad@example.com");
    }

    @Test
    void errorOnAPublicPage_isNotSentToTheLoginPage() throws Exception {
        HttpResponse<String> response = post("/login", "username=admin%40example.com&password=admin123");
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("Access denied");
    }

    @Test
    void disablingAnAccount_endsItsOpenSession() throws Exception {
        logIn("advisor@example.com", "advisor123");
        assertThat(open("/customers").statusCode()).isEqualTo(200);

        Long id = accountRepository.findByEmailIgnoreCase("advisor@example.com").orElseThrow().getId();
        accountService.setEnabled(id, false, "admin@example.com");
        assertThat(open("/customers").uri().getPath()).isEqualTo("/login");

        accountService.setEnabled(id, true, "admin@example.com");
    }

    @Test
    void unknownPage_showsAnErrorPage_notJson() throws Exception {
        logIn("admin@example.com", "admin123");
        HttpResponse<String> missing = open("/customers/999999");
        assertThat(missing.statusCode()).isEqualTo(404);
        assertThat(missing.body()).contains("Page not found", "Back to home");
        assertThat(open("/no-such-page").body()).contains("Page not found");
        assertThat(open("/customers/abc").body()).contains("Something went wrong");
    }

    @Test
    void h2Console_opensWithoutLogin_andMayBeFramed() throws Exception {
        HttpResponse<String> console = open("/h2-console/");
        assertThat(console.statusCode()).isEqualTo(200);
        assertThat(console.headers().firstValue("X-Frame-Options")).contains("SAMEORIGIN");
        assertThat(post("/h2-console/login.do", "user=sa").statusCode()).isEqualTo(200);
    }

    private HttpResponse<String> logIn(String email, String password) throws Exception {
        Matcher token = CSRF.matcher(open("/login").body());
        assertThat(token.find()).as("login form has a CSRF token").isTrue();
        return post("/login", "username=" + encode(email) + "&password=" + encode(password)
                + "&_csrf=" + encode(token.group(1)));
    }

    private HttpResponse<String> open(String path) throws IOException, InterruptedException {
        return send(request(path).GET());
    }

    private HttpResponse<String> post(String path, String form) throws IOException, InterruptedException {
        return send(request(path).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8");
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws IOException, InterruptedException {
        return browser.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
