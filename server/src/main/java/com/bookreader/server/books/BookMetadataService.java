package com.bookreader.server.books;

import java.util.Locale;
import java.util.Optional;

import com.bookreader.server.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

/** Looks up book details in Google Books and caches answers so repeated imports do not hit the API. */
@Service
public class BookMetadataService {

    private static final Logger log = LoggerFactory.getLogger(BookMetadataService.class);

    private final GoogleBooksClient client;

    public BookMetadataService(GoogleBooksClient client) {
        this.client = client;
    }

    @Cacheable(cacheNames = "book-metadata", key = "#root.target.cacheKey(#title, #author)")
    public Optional<BookMetadata> find(String title, String author) {
        try {
            return client.search(title.trim(), author == null ? null : author.trim());
        } catch (RestClientException e) {
            log.warn("Google Books request failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Book metadata service is temporarily unavailable");
        }
    }

    public String cacheKey(String title, String author) {
        return (title.trim() + "|" + (author == null ? "" : author.trim())).toLowerCase(Locale.ROOT);
    }
}
