package de.faridzaid.kreditantrag.loanapplication;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import de.faridzaid.kreditantrag.TestcontainersConfiguration;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;

/**
 * Two approvers decide on the same application at the same moment, over real HTTP so that each
 * request runs in its own thread and transaction. Whichever loses, either the version check in the
 * entity or Hibernate's optimistic lock must turn it into a 409, and its history entry must be
 * rolled back.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.liquibase.contexts=schema")
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
@Sql(statements = "TRUNCATE status_history, loan_application")
class ConcurrentDecisionIT {

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    final HttpClient http = HttpClient.newHttpClient();

    @Test
    void onlyOneOfTwoSimultaneousDecisionsSucceeds() throws Exception {
        String id = JsonPath.read(send("clerk", "POST", "/api/v1/loan-applications", """
                {"applicantName": "Max Mustermann", "amount": 80000.00, "termMonths": 120, "purpose": "REAL_ESTATE"}
                """).body(), "$.id");
        String transitions = "/api/v1/loan-applications/" + id + "/transitions";
        send("clerk", "POST", transitions, "{\"action\": \"SUBMIT\", \"version\": 0}");
        send("approver", "POST", transitions, "{\"action\": \"START_REVIEW\", \"version\": 1}");

        var start = new CountDownLatch(1);
        Callable<Integer> approve = () -> {
            start.await();
            return send("approver", "POST", transitions, "{\"action\": \"APPROVE\", \"version\": 2}").statusCode();
        };
        Callable<Integer> reject = () -> {
            start.await();
            return send("manager", "POST", transitions,
                    "{\"action\": \"REJECT\", \"comment\": \"Zu hohes Risiko\", \"version\": 2}").statusCode();
        };

        List<Integer> statusCodes;
        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<Integer> first = executor.submit(approve);
            Future<Integer> second = executor.submit(reject);
            start.countDown();
            statusCodes = List.of(first.get(), second.get());
        }

        assertThat(statusCodes).containsExactlyInAnyOrder(200, 409);
        Integer decisions = jdbc.queryForObject(
                "SELECT count(*) FROM status_history WHERE loan_application_id = ?::uuid AND from_status = 'IN_REVIEW'",
                Integer.class, id);
        assertThat(decisions).isEqualTo(1);
    }

    private HttpResponse<String> send(String username, String method, String path, String json) throws Exception {
        String credentials = Base64.getEncoder().encodeToString((username + ":demo").getBytes(StandardCharsets.UTF_8));
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Authorization", "Basic " + credentials)
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
