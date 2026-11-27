package com.bookreader.server.books;

import java.util.List;

/** Book details found in Google Books, used by the app to show a cover and description. */
public record BookMetadata(
        String title,
        List<String> authors,
        String description,
        String publishedDate,
        Integer pageCount,
        String language,
        String coverUrl) {
}
