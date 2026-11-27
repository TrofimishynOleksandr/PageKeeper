package com.bookreader.server.books;

import java.util.List;
import java.util.Optional;

import com.bookreader.server.config.GoogleBooksProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** Thin HTTP client for GET /volumes of the Google Books API. */
@Component
public class GoogleBooksClient {

    private final RestClient restClient;
    private final String apiKey;

    public GoogleBooksClient(RestClient.Builder builder, GoogleBooksProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.timeout());
        requestFactory.setReadTimeout(properties.timeout());
        this.restClient = builder.baseUrl(properties.baseUrl()).requestFactory(requestFactory).build();
        this.apiKey = properties.apiKey();
    }

    /** Returns the best match or empty when Google Books knows nothing about the book. */
    public Optional<BookMetadata> search(String title, String author) {
        String query = "intitle:" + title + (StringUtils.hasText(author) ? " inauthor:" + author : "");
        VolumesResponse response = restClient.get()
                .uri(uri -> {
                    uri.path("/volumes")
                            .queryParam("q", "{q}")
                            .queryParam("maxResults", 1)
                            .queryParam("printType", "books");
                    if (StringUtils.hasText(apiKey)) {
                        uri.queryParam("key", "{key}");
                        return uri.build(query, apiKey);
                    }
                    return uri.build(query);
                })
                .retrieve()
                .body(VolumesResponse.class);
        if (response == null || response.items() == null || response.items().isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(response.items().get(0).volumeInfo()).map(GoogleBooksClient::toMetadata);
    }

    private static BookMetadata toMetadata(VolumeInfo info) {
        String cover = null;
        if (info.imageLinks() != null) {
            cover = info.imageLinks().thumbnail() != null ? info.imageLinks().thumbnail() : info.imageLinks().smallThumbnail();
        }
        if (cover != null && cover.startsWith("http://")) {
            cover = "https://" + cover.substring("http://".length()); // Android blocks plain HTTP by default
        }
        return new BookMetadata(info.title(), info.authors() == null ? List.of() : info.authors(),
                info.description(), info.publishedDate(), info.pageCount(), info.language(), cover);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record VolumesResponse(int totalItems, List<Item> items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Item(VolumeInfo volumeInfo) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record VolumeInfo(String title, List<String> authors, String description, String publishedDate,
                      Integer pageCount, String language, ImageLinks imageLinks) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ImageLinks(String smallThumbnail, String thumbnail) {
    }
}
