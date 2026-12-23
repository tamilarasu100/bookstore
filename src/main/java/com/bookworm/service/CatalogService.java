package com.bookworm.service;

import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Category;
import com.bookworm.domain.OrderItem;
import com.bookworm.domain.OrderStatus;
import com.bookworm.domain.PurchaseOrder;
import com.bookworm.dto.Dto.AuthorDto;
import com.bookworm.dto.Dto.BookDetail;
import com.bookworm.dto.Dto.BookSummary;
import com.bookworm.dto.Dto.CategoryDto;
import com.bookworm.dto.Dto.HomeResponse;
import com.bookworm.dto.Dto.PageResponse;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AuthorRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CategoryRepository;
import com.bookworm.repository.OrderRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CatalogService {

    private static final int SECTION_SIZE = 6;

    private final BookRepository books;
    private final CategoryRepository categories;
    private final AuthorRepository authors;
    private final OrderRepository orders;
    private final Mapper mapper;

    public CatalogService(BookRepository books, CategoryRepository categories, AuthorRepository authors,
                          OrderRepository orders, Mapper mapper) {
        this.books = books;
        this.categories = categories;
        this.authors = authors;
        this.orders = orders;
        this.mapper = mapper;
    }

    public List<CategoryDto> categories() {
        return categories.findAll(Sort.by("id")).stream()
                .map(c -> new CategoryDto(c.getId(), c.getName()))
                .toList();
    }

    public PageResponse<BookSummary> search(String q, String category, String language, BookFormat format,
                                            BigDecimal minPrice, BigDecimal maxPrice, String sort,
                                            int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sortFor(sort));
        Page<Book> result = books.findAll(
                BookSpecifications.filter(q, category, language, format, minPrice, maxPrice), pageable);
        return new PageResponse<>(result.getContent().stream().map(mapper::toSummary).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private static Sort sortFor(String sort) {
        String key = sort == null || sort.isBlank() ? "relevance" : sort.trim().toLowerCase();
        return switch (key) {
            case "relevance" -> Sort.by(Sort.Order.desc("soldCount"), Sort.Order.desc("rating"));
            case "price_asc" -> Sort.by("price").ascending();
            case "price_desc" -> Sort.by("price").descending();
            case "rating" -> Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("reviewCount"));
            case "newest" -> Sort.by("publishedDate").descending();
            default -> throw ApiException.badRequest(
                    "Unknown sort '" + sort + "'. Use relevance, price_asc, price_desc, rating or newest");
        };
    }

    public HomeResponse home(Long userId) {
        List<Book> bestsellers = books.findAll(PageRequest.of(0, SECTION_SIZE,
                Sort.by(Sort.Order.desc("soldCount"), Sort.Order.desc("rating")))).getContent();
        List<Book> newLaunches = books.findAll(PageRequest.of(0, SECTION_SIZE,
                Sort.by("publishedDate").descending())).getContent();
        return new HomeResponse(
                recommendedFor(userId, SECTION_SIZE).stream().map(mapper::toSummary).toList(),
                bestsellers.stream().map(mapper::toSummary).toList(),
                newLaunches.stream().map(mapper::toSummary).toList());
    }

    public BookDetail book(Long id) {
        return mapper.toDetail(findBook(id));
    }

    /** "Related Reads": same-category books, topped up with the best rated ones. */
    public List<BookSummary> related(Long bookId, int limit) {
        Book book = findBook(bookId);
        Set<Long> exclude = new LinkedHashSet<>(Set.of(bookId));
        return pick(categoryIds(List.of(book)), exclude, limit).stream().map(mapper::toSummary).toList();
    }

    /** Recommendations driven by the categories of books the user already bought. */
    List<Book> recommendedFor(Long userId, int limit) {
        List<Book> purchased = purchasedBooks(userId);
        Set<Long> exclude = new LinkedHashSet<>();
        purchased.forEach(b -> exclude.add(b.getId()));
        return pick(categoryIds(purchased), exclude, limit);
    }

    /** Distinct books from the user's paid orders, most recently bought first ("Buy It Again"). */
    List<Book> purchasedBooks(Long userId) {
        List<Book> result = new ArrayList<>();
        Set<Long> seen = new LinkedHashSet<>();
        for (PurchaseOrder order : orders.findByUserIdAndStatusOrderByCreatedAtDesc(userId, OrderStatus.PAID)) {
            for (OrderItem item : order.getItems()) {
                if (seen.add(item.getBook().getId())) {
                    result.add(item.getBook());
                }
            }
        }
        return result;
    }

    public List<BookSummary> buyAgain(Long userId) {
        return purchasedBooks(userId).stream().map(mapper::toSummary).toList();
    }

    private static Set<Long> categoryIds(Collection<Book> source) {
        Set<Long> ids = new LinkedHashSet<>();
        for (Book b : source) {
            for (Category c : b.getCategories()) {
                ids.add(c.getId());
            }
        }
        return ids;
    }

    private List<Book> pick(Set<Long> categoryIds, Set<Long> exclude, int limit) {
        Set<Long> excluded = new LinkedHashSet<>(exclude);
        List<Book> result = new ArrayList<>();
        if (!categoryIds.isEmpty()) {
            List<Long> excludeParam = excluded.isEmpty() ? List.of(-1L) : List.copyOf(excluded);
            result.addAll(books.findInCategories(categoryIds, excludeParam, PageRequest.of(0, limit)));
        }
        if (result.size() < limit) {
            result.forEach(b -> excluded.add(b.getId()));
            List<Book> top = books.findAll(PageRequest.of(0, limit + excluded.size(),
                    Sort.by(Sort.Order.desc("rating"), Sort.Order.desc("soldCount")))).getContent();
            for (Book b : top) {
                if (result.size() >= limit) {
                    break;
                }
                if (!excluded.contains(b.getId())) {
                    result.add(b);
                }
            }
        }
        return result;
    }

    public List<AuthorDto> authors() {
        return authors.findAll(Sort.by("name")).stream().map(mapper::toAuthor).toList();
    }

    public AuthorDto author(Long id) {
        return mapper.toAuthor(findAuthor(id));
    }

    public List<BookSummary> booksByAuthor(Long authorId) {
        findAuthor(authorId);
        return books.findByAuthorIdOrderByRatingDesc(authorId).stream().map(mapper::toSummary).toList();
    }

    Book findBook(Long id) {
        return books.findById(id).orElseThrow(() -> ApiException.notFound("Book", id));
    }

    private Author findAuthor(Long id) {
        return authors.findById(id).orElseThrow(() -> ApiException.notFound("Author", id));
    }
}
