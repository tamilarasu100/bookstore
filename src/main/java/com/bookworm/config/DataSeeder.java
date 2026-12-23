package com.bookworm.config;

import com.bookworm.domain.Address;
import com.bookworm.domain.AppUser;
import com.bookworm.domain.Author;
import com.bookworm.domain.Book;
import com.bookworm.domain.BookFormat;
import com.bookworm.domain.Category;
import com.bookworm.domain.Coupon;
import com.bookworm.domain.Review;
import com.bookworm.domain.ShippingAddress;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.AuthorRepository;
import com.bookworm.repository.BookRepository;
import com.bookworm.repository.CategoryRepository;
import com.bookworm.repository.CouponRepository;
import com.bookworm.repository.ReviewRepository;
import com.bookworm.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Loads the sample catalogue shown in the wireframes into the in-memory database on startup. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final String[] CATEGORY_NAMES = {
            "Romance", "Mystery", "Science Fiction", "Fantasy", "Historical", "Biography", "Self-help",
            "Memoir", "Travel", "Cooking", "Children's", "Young Adult", "Comics & Graphic Novels", "Poetry",
            "Drama", "Science", "Philosophy", "Religion", "Language Learning",
            // genre tags used on the book cards
            "Non-fiction", "Fiction", "Thriller", "Horror", "Love"
    };

    private final CategoryRepository categoryRepo;
    private final AuthorRepository authorRepo;
    private final BookRepository bookRepo;
    private final UserRepository userRepo;
    private final AddressRepository addressRepo;
    private final ReviewRepository reviewRepo;
    private final CouponRepository couponRepo;

    private final Map<String, Category> categories = new LinkedHashMap<>();
    private final Map<String, Author> authors = new LinkedHashMap<>();

    public DataSeeder(CategoryRepository categoryRepo, AuthorRepository authorRepo, BookRepository bookRepo,
                      UserRepository userRepo, AddressRepository addressRepo, ReviewRepository reviewRepo,
                      CouponRepository couponRepo) {
        this.categoryRepo = categoryRepo;
        this.authorRepo = authorRepo;
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
        this.addressRepo = addressRepo;
        this.reviewRepo = reviewRepo;
        this.couponRepo = couponRepo;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (String name : CATEGORY_NAMES) {
            categories.put(name, categoryRepo.save(new Category(name)));
        }
        seedAuthors();
        seedBooks();
        seedUsersAndExtras();
    }

    private void seedAuthors() {
        author("Arjun Patel", "Arjun Patel writes about focus, deep work and building habits that last.");
        author("Raj Patel", "Raj Patel is an educator who studies how adults learn throughout their lives.");
        author("James Wright", "James Wright is a speaker and coach on goal setting and personal growth.");
        author("James Adams", "James Adams writes atmospheric mysteries set in forgotten places.");
        author("Jessica Martin", "Jessica Martin is a romance novelist with a love for starry skies.");
        author("Laura Mitchell", "Laura Mitchell writes science fiction about humanity's future in space.");
        author("Daniel Reed", "Daniel Reed is a writer, minimalist, and productivity coach based in San Francisco. "
                + "With a passion for intentional living, Daniel has dedicated his career to helping individuals "
                + "simplify their lives - one habit, one space, and one thought at a time. He is the author of "
                + "The Joy of Minimalism, an acclaimed guide to decluttering both physically and mentally.");
        author("Clara Nelson", "Clara Nelson writes chilling mysteries and quiet horror.");
        author("Emily Parker", "Emily Parker writes heartwarming stories for children and families.");
        author("Anita Sharma", "Anita Sharma writes about everyday life in Hindi.");
    }

    private void author(String name, String bio) {
        String photo = "/authors/" + name.toLowerCase().replace(' ', '-') + ".jpg";
        authors.put(name, authorRepo.save(new Author(name, bio, photo)));
    }

    private void seedBooks() {
        book("The Art of Focus", "Arjun Patel",
                "Practical guide to mastering focus & boosting productivity every day.", 399, BookFormat.PAPERBACK,
                "English", "Bright Press", 4.5, 620, 40, 120, "Self-help", "Non-fiction");
        book("The Art of Learning", "Raj Patel",
                "Master the mindset and methods for effective lifelong learning.", 259, BookFormat.PAPERBACK,
                "English", "Bright Press", 4.4, 540, 35, 150, "Self-help", "Non-fiction");
        book("The Path to Success", "James Wright",
                "A practical guide to achieving goals with clarity and confidence.", 359, BookFormat.PAPERBACK,
                "English", "Summit Books", 4.3, 480, 25, 200, "Self-help", "Non-fiction");
        book("The Midnight Hour", "James Adams",
                "Haunting tale of a man's journey & the shadows of a forgotten past.", 299, BookFormat.PAPERBACK,
                "English", "Nightfall Publishing", 4.6, 1200, 50, 90, "Mystery", "Fiction", "Thriller", "Horror");
        book("Beneath the Stars", "Jessica Martin",
                "A heartwarming tale, where two souls discover who you need.", 499, BookFormat.HARDCOVER,
                "English", "Starlight House", 4.7, 980, 30, 60, "Romance", "Fiction", "Love", "Drama");
        book("The Final Frontier", "Laura Mitchell",
                "A mission to space secrets to change humanity forever.", 359, BookFormat.PAPERBACK,
                "English", "Orbit Books", 4.5, 850, 45, 45, "Science Fiction", "Fiction", "Thriller");
        book("Joy of Minimalism", "Daniel Reed",
                "Declutter your life to uncover peace, clarity, and joy.", 149, BookFormat.PAPERBACK,
                "English", "ABC Publishers", 5.0, 145, 60, 10, "Self-help", "Non-fiction");
        book("The Vanishing House", "Clara Nelson",
                "A chilling mystery unfolds within a house that disappears.", 99, BookFormat.EBOOK,
                "English", "Nightfall Publishing", 4.1, 300, 0, 7, "Mystery", "Fiction", "Horror");
        book("The Lost Kitten", "Emily Parker",
                "A heartwarming tale of courage, friendship, and feline adventure.", 339, BookFormat.HARDCOVER,
                "English", "Little Leaf", 4.8, 400, 25, 3, "Children's", "Fiction");
        book("Simple Living", "Daniel Reed",
                "Small daily choices that add up to a calmer, lighter life.", 199, BookFormat.EBOOK,
                "English", "ABC Publishers", 4.2, 210, 0, 20, "Self-help", "Non-fiction");
        book("Dil Ki Baatein", "Anita Sharma",
                "Rozmarra ki zindagi ki chhoti chhoti kahaniyan.", 179, BookFormat.PAPERBACK,
                "Hindi", "Kamal Prakashan", 4.0, 90, 20, 30, "Memoir", "Non-fiction");
        book("Cooking with Spice", "Anita Sharma",
                "Everyday Indian recipes with simple ingredients.", 449, BookFormat.HARDCOVER,
                "English", "Kamal Prakashan", 4.4, 160, 15, 75, "Cooking", "Non-fiction");
    }

    private void book(String title, String authorName, String description, int price, BookFormat format,
                      String language, String publisher, double rating, int sold, int stock, int publishedDaysAgo,
                      String... categoryNames) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthor(authors.get(authorName));
        b.setDescription(description);
        b.setPrice(BigDecimal.valueOf(price).setScale(2));
        b.setFormat(format);
        b.setLanguage(language);
        b.setPublisher(publisher);
        String slug = title.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        b.setCoverUrl("/covers/" + slug + ".jpg");
        b.setBackCoverUrl("/covers/" + slug + "-back.jpg");
        b.setRating(rating);
        b.setSoldCount(sold);
        b.setStock(stock);
        b.setPublishedDate(LocalDate.now().minusDays(publishedDaysAgo));
        for (String c : categoryNames) {
            b.getCategories().add(categories.get(c));
        }
        bookRepo.save(b);
    }

    private void seedUsersAndExtras() {
        AppUser tamil = userRepo.save(new AppUser("Tamil", "tamil@example.com", "9876543210", 100));
        AppUser john = userRepo.save(new AppUser("John Smith", "john.smith@example.com", "9123456780", 0));

        Address home = new Address();
        home.setUser(tamil);
        home.setDetails(new ShippingAddress("Tamilarasu", "S", "12, MG Road", "Indiranagar", "Bengaluru", "560038",
                "Karnataka", "India", "tamil@example.com", "+91", "9876543210"));
        addressRepo.save(home);

        Book joy = bookRepo.findAll().stream().filter(b -> b.getTitle().equals("Joy of Minimalism")).findFirst()
                .orElseThrow();
        Review review = new Review();
        review.setBook(joy);
        review.setUser(john);
        review.setRating(5);
        review.setComment("Delivers large amounts of content in a small space. Loved it!");
        reviewRepo.save(review);
        joy.setReviewCount(1);

        couponRepo.save(new Coupon("WELCOME100", BigDecimal.valueOf(100), BigDecimal.valueOf(300)));
    }
}
