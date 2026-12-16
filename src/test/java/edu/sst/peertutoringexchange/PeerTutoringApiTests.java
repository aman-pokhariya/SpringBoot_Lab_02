package edu.sst.peertutoringexchange;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:labtests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PeerTutoringApiTests {

    @LocalServerPort int port;
    @Autowired ObjectMapper json;
    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void profileUpdatesAndExactTagSearch() throws Exception {
        JsonNode asha = request("POST", "/profiles", """
                {"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}
                """, 201);
        assertThat(asha.propertyNames()).containsExactlyInAnyOrder("id", "name", "email", "bio", "tags");
        long id = asha.get("id").asLong();
        String path = "/profiles/" + id;
        assertThat(rows("/profiles")).contains(asha);
        assertThat(get(path)).isEqualTo(asha);
        assertThat(rows("/profiles/search?tag=JaVa")).containsExactly(asha);
        assertThat(rows("/profiles/search?tag=jav")).isEmpty();

        JsonNode replaced = request("PUT", path, """
                {"name":"Asha R","email":"asha.r@example.test","bio":"Spring tutor","tags":["Spring","spring","JPA"]}
                """, 200);
        assertThat(replaced.get("id").asLong()).isEqualTo(id);
        assertThat(replaced.get("name").asString()).isEqualTo("Asha R");
        assertTags(replaced, "spring", "jpa");
        assertThat(rows("/profiles/search?tag=java")).isEmpty();
        List<JsonNode> matches = rows("/profiles/search?tag=SPRING");
        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).get("id").asLong()).isEqualTo(id);
        assertTags(matches.get(0), "spring", "jpa");

        JsonNode patched = request("PATCH", path, "{\"bio\":\"Evening sessions\"}", 200);
        assertThat(patched.get("bio").asString()).isEqualTo("Evening sessions");
        assertThat(patched.get("email").asString()).isEqualTo("asha.r@example.test");
        assertTags(patched, "spring", "jpa");
        JsonNode persisted = get(path);
        assertThat(persisted.get("bio").asString()).isEqualTo("Evening sessions");
        assertThat(persisted.get("name").asString()).isEqualTo("Asha R");
        assertTags(persisted, "spring", "jpa");
    }

    @Test
    void listingsCanMoveBetweenOwnersWithoutLosingOtherFields() throws Exception {
        long first = createProfile("first");
        long second = createProfile("second");
        String body = """
                {"title":"Java collections practice","description":"Beginner exercises on lists and maps",
                 "tags":["collections"],"ownerId":%d}
                """;
        JsonNode listing = request("POST", "/listings", body.formatted(first), 201);
        assertThat(listing.propertyNames()).containsExactlyInAnyOrder("id", "title", "description", "tags", "ownerId");
        long id = listing.get("id").asLong();
        String path = "/listings/" + id;
        assertThat(get(path)).isEqualTo(listing);
        assertThat(rows("/listings")).contains(listing);
        assertThat(rows("/listings/by-owner/" + first)).containsExactly(listing);
        assertThat(rows("/listings/by-owner/" + second)).isEmpty();
        assertThat(rows("/listings/search?tag=COLLECTIONS")).containsExactly(listing);
        assertThat(rows("/listings/search?tag=collection")).isEmpty();

        JsonNode replaced = request("PUT", path, """
                {"title":"Sorting","description":"Compare sorting algorithms","tags":["DSA","dsa"],"ownerId":%d}
                """.formatted(first), 200);
        assertThat(replaced.get("id").asLong()).isEqualTo(id);
        assertTags(replaced, "dsa");
        assertThat(rows("/listings/search?tag=collections")).isEmpty();
        assertThat(rows("/listings/search?tag=dsa")).containsExactly(replaced);

        JsonNode moved = request("PATCH", path, "{\"ownerId\":" + second + "}", 200);
        assertThat(moved.get("ownerId").asLong()).isEqualTo(second);
        assertThat(moved.get("title").asString()).isEqualTo("Sorting");
        assertThat(moved.get("description").asString()).isEqualTo("Compare sorting algorithms");
        assertTags(moved, "dsa");
        assertThat(get(path)).isEqualTo(moved);
        assertThat(rows("/listings/by-owner/" + first)).isEmpty();
        assertThat(rows("/listings/by-owner/" + second)).containsExactly(moved);

        request("PUT", path, "{\"title\":\"Incomplete\"}", 400);
        request("PATCH", path, "{\"title\":\"  \"}", 400);
        request("PATCH", path, "{\"ownerId\":null}", 400);
        request("PATCH", path, "{\"ownerId\":" + Long.MAX_VALUE + "}", 404);
        request("POST", "/listings", body.formatted(Long.MAX_VALUE), 404);
        assertThat(get(path)).isEqualTo(moved);
        assertTags(request("PATCH", path, "{\"tags\":[]}", 200));
    }

    @Test
    void duplicateEmailsAndInvalidRequestsLeaveTheProfileUnchanged() throws Exception {
        createProfile("taken");
        String path = "/profiles/" + createProfile("original");
        JsonNode before = get(path);
        String duplicate = """
                {"name":"Tutor","email":"TAKEN@example.test","bio":"New bio","tags":[]}
                """;
        request("POST", "/profiles", duplicate, 409);
        request("PUT", path, duplicate, 409);
        request("PATCH", path, "{\"email\":\"Taken@example.test\"}", 409);
        request("POST", "/profiles", "{\"name\":\"Tutor\",\"bio\":\"Teaching\",\"email\":\"t@example.test\"}", 400);
        request("PUT", path, "{\"name\":\"Incomplete\"}", 400);
        request("PATCH", path, "{\"bio\":null}", 400);
        request("PATCH", path, "{\"name\":\"  \"}", 400);
        request("PATCH", path, "{\"tags\":[\"  \"]}", 400);
        assertThat(get(path)).isEqualTo(before);
        request("GET", "/profiles/" + Long.MAX_VALUE, null, 404);
        request("GET", "/listings/" + Long.MAX_VALUE, null, 404);
        request("GET", "/listings/by-owner/" + Long.MAX_VALUE, null, 404);
    }

    private long createProfile(String alias) throws Exception {
        return request("POST", "/profiles", """
                {"name":"Tutor","email":"%s@example.test","bio":"Teaches programming","tags":[]}
                """.formatted(alias), 201).get("id").asLong();
    }

    private void assertTags(JsonNode row, String... tags) {
        assertThat(row.get("tags").isArray()).isTrue();
        assertThat(row.get("tags").valueStream().map(t -> t.asString().toLowerCase(Locale.ROOT)))
                .containsExactlyInAnyOrder(tags);
    }

    private List<JsonNode> rows(String path) throws Exception {
        JsonNode result = get(path);
        assertThat(result.isArray()).isTrue();
        return result.valueStream().toList();
    }

    private JsonNode get(String path) throws Exception {
        return request("GET", path, null, 200);
    }

    private JsonNode request(String method, String path, String body, int expected) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api" + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s returned %s", method, path, response.body()).isEqualTo(expected);
        return expected < 400 ? json.readTree(response.body()) : null;
    }
}
