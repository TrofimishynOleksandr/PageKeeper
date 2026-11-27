package com.bookreader.server.books;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import com.bookreader.server.config.GoogleBooksProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

/** Runs the client against a local fake of the Google Books API. */
class GoogleBooksClientTest {

    private HttpServer server;
    private final AtomicReference<String> lastQuery = new AtomicReference<>();
    private volatile String responseBody;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/books/v1/volumes", exchange -> {
            lastQuery.set(URLDecoder.decode(exchange.getRequestURI().getRawQuery(), StandardCharsets.UTF_8));
            byte[] body = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private GoogleBooksClient client(String apiKey) {
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/books/v1";
        return new GoogleBooksClient(RestClient.builder(), new GoogleBooksProperties(baseUrl, apiKey, Duration.ofSeconds(2)));
    }

    @Test
    void mapsFirstVolumeAndForcesHttpsCover() {
        responseBody = """
                {"totalItems":1,"items":[{"volumeInfo":{
                  "title":"Лісова пісня","authors":["Леся Українка"],"publishedDate":"1911",
                  "pageCount":120,"language":"uk","description":"Драма-феєрія",
                  "imageLinks":{"smallThumbnail":"http://books.google.com/s.jpg","thumbnail":"http://books.google.com/t.jpg"},
                  "unknownField":42}}]}
                """;

        BookMetadata metadata = client("my-key").search("Лісова пісня", "Леся Українка").orElseThrow();

        assertThat(metadata.title()).isEqualTo("Лісова пісня");
        assertThat(metadata.authors()).containsExactly("Леся Українка");
        assertThat(metadata.pageCount()).isEqualTo(120);
        assertThat(metadata.coverUrl()).isEqualTo("https://books.google.com/t.jpg");
        assertThat(lastQuery.get()).contains("q=intitle:Лісова пісня inauthor:Леся Українка").contains("key=my-key");
    }

    @Test
    void returnsEmptyWhenNothingFound() {
        responseBody = "{\"totalItems\":0}";

        assertThat(client(null).search("Unknown book", null)).isEmpty();
        assertThat(lastQuery.get()).doesNotContain("key=").doesNotContain("inauthor");
    }
}
