package com.bookworm.web;

import com.bookworm.domain.BookFormat;
import com.bookworm.dto.Dto.AuthorDto;
import com.bookworm.dto.Dto.BookDetail;
import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.dto.Dto.CategoryDto;
import com.bookworm.dto.Dto.HomeResponse;
import com.bookworm.dto.Dto.PageResponse;
import com.bookworm.service.CatalogService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService catalog;

    public CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    /** Sidebar categories. */
    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return catalog.categories();
    }

    /** Landing page sections: recommended for the user, bestsellers, new launches. */
    @GetMapping("/books/home")
    public HomeResponse home(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return catalog.home(userId);
    }

    /** Catalogue with search, category, language, format, price filters and sorting. */
    @GetMapping("/books")
    public PageResponse<BookSummary> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) BookFormat format,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "relevance") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return catalog.search(q, category, language, format, minPrice, maxPrice, sort, page, size);
    }

    @GetMapping("/books/{id}")
    public BookDetail book(@PathVariable Long id) {
        return catalog.book(id);
    }

    @GetMapping("/books/{id}/related")
    public List<BookSummary> related(@PathVariable Long id, @RequestParam(defaultValue = "3") int limit) {
        return catalog.related(id, Math.min(Math.max(limit, 1), 20));
    }

    /** "My Writers". */
    @GetMapping("/authors")
    public List<AuthorDto> authors() {
        return catalog.authors();
    }

    @GetMapping("/authors/{id}")
    public AuthorDto author(@PathVariable Long id) {
        return catalog.author(id);
    }

    @GetMapping("/authors/{id}/books")
    public List<BookSummary> booksByAuthor(@PathVariable Long id) {
        return catalog.booksByAuthor(id);
    }
}
