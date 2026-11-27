package com.bookreader.server.books;

import com.bookreader.server.common.ApiException;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
public class BookMetadataController {

    private final BookMetadataService service;

    public BookMetadataController(BookMetadataService service) {
        this.service = service;
    }

    /** Example: GET /api/books/metadata?title=Лісова пісня&author=Леся Українка */
    @GetMapping("/metadata")
    public BookMetadata metadata(@RequestParam @NotBlank @Size(max = 255) String title,
                                 @RequestParam(required = false) @Size(max = 255) String author) {
        return service.find(title, author)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No book found for this title"));
    }
}
