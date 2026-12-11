package kz.platonus;

import static org.junit.jupiter.api.Assertions.*;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {
    @TempDir Path directory;
    private Main app;
    private final HttpClient client = HttpClient.newHttpClient();
    @BeforeEach void start() throws Exception { app = new Main(directory.resolve("data.json"), 0); }
    @AfterEach void stop() { app.close(); }
    private HttpResponse<String> request(String method, String path, String body, boolean header) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + path));
        if (header) builder.header("X-Platonus", "1");
        return client.send(builder.method(method, HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }
    @Test void servesTheWebsiteAndItsAssets() throws Exception {
        assertTrue(request("GET", "/", "", false).body().contains("platonus"));
        assertEquals(200, request("GET", "/app.js", "", false).statusCode());
        assertEquals(200, request("GET", "/style.css", "", false).statusCode());
        assertEquals(200, request("GET", "/icons.svg", "", false).statusCode());
        assertEquals(404, request("GET", "/missing", "", false).statusCode());
    }
    @Test void stateComesFromTheJavaRegistry() throws Exception {
        var state = JsonParser.parseString(request("GET", "/api/state", "", false).body()).getAsJsonObject();
        assertEquals(6, state.getAsJsonArray("students").size());
        assertEquals(3, state.getAsJsonArray("teachers").size());
        assertEquals(24, state.getAsJsonArray("grades").size());
    }
    @Test void createsAndDeletesAStudentThroughHttp() throws Exception {
        String fields = "name=HTTP+Test&studentID=HTTP001&group=NEW&year=2026&age=20&email=test%40example.test";
        assertEquals(200, request("POST", "/api/students", fields, true).statusCode());
        var students = JsonParser.parseString(request("GET", "/api/state", "", false).body()).getAsJsonObject().getAsJsonArray("students");
        assertEquals(7, students.size());
        String id = students.get(6).getAsJsonObject().get("id").getAsString();
        assertEquals(200, request("DELETE", "/api/students?id=" + id, "", true).statusCode());
    }
    @Test void invalidGradeGets400AndLeavesTheStateIntact() throws Exception {
        String before = request("GET", "/api/state", "", false).body();
        assertEquals(400, request("POST", "/api/grades", "studentId=s1&courseId=c1&score=101", true).statusCode());
        assertEquals(before, request("GET", "/api/state", "", false).body());
    }
    @Test void exportsDownloadableCsv() throws Exception {
        var csv = request("GET", "/api/transcript.csv?studentId=s1", "", false);
        assertEquals(200, csv.statusCode());
        assertTrue(csv.headers().firstValue("Content-Type").orElseThrow().contains("text/csv"));
        assertTrue(csv.headers().firstValue("Content-Disposition").orElseThrow().contains("attachment"));
        assertTrue(csv.body().contains("OOP201"));
    }
    @Test void rejectsMissingHeaderAndForeignOrigin() throws Exception {
        assertEquals(403, request("POST", "/api/grades", "score=90", false).statusCode());
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + app.port() + "/api/grades"))
                .header("X-Platonus", "1").header("Origin", "https://other.example")
                .POST(HttpRequest.BodyPublishers.ofString("studentId=s1&courseId=c1&score=90")).build();
        assertEquals(403, client.send(request, HttpResponse.BodyHandlers.ofString()).statusCode());
    }
    @Test void unknownIdsAndOversizedRequestsAreRejected() throws Exception {
        assertEquals(400, request("DELETE", "/api/students?id=missing", "", true).statusCode());
        assertEquals(400, request("POST", "/api/students", "x=" + "a".repeat(33_000), true).statusCode());
    }
}
