package com.bookworm;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bookworm.repository.BookRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookStoreApiTest {

    private static final String GOOD_CARD = """
            {"method":"CREDIT_CARD","cardNumber":"4111 1111 1111 1111","nameOnCard":"Tamil","cvv":"123","expiry":"12/2099"}
            """;
    private static final String DECLINED_CARD = """
            {"method":"DEBIT_CARD","cardNumber":"4000000000000002","nameOnCard":"Tamil","cvv":"123","expiry":"12/2099"}
            """;

    @Autowired
    MockMvc mvc;
    @Autowired
    BookRepository books;
    @Autowired
    ObjectMapper json;

    private long idOf(String title) {
        return books.findAll().stream().filter(b -> b.getTitle().equals(title)).findFirst().orElseThrow().getId();
    }

    @Test
    void catalogueFiltersSortsAndSections() throws Exception {
        mvc.perform(get("/api/categories")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Romance"));

        mvc.perform(get("/api/books").param("category", "Self-help").param("sort", "price_asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Joy of Minimalism"))
                .andExpect(jsonPath("$.totalElements").value(5));

        mvc.perform(get("/api/books").param("q", "clara"))
                .andExpect(jsonPath("$.content[0].title").value("The Vanishing House"));
        mvc.perform(get("/api/books").param("language", "Hindi"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/books").param("format", "EBOOK").param("maxPrice", "150"))
                .andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/books").param("sort", "bogus")).andExpect(status().isBadRequest());

        mvc.perform(get("/api/books/home")).andExpect(status().isOk())
                .andExpect(jsonPath("$.recommended", hasSize(6)))
                .andExpect(jsonPath("$.bestsellers[0].title").value("The Midnight Hour"))
                .andExpect(jsonPath("$.newLaunches[0].title").value("The Lost Kitten"));

        long joy = idOf("Joy of Minimalism");
        mvc.perform(get("/api/books/" + joy)).andExpect(status().isOk())
                .andExpect(jsonPath("$.author.name").value("Daniel Reed"))
                .andExpect(jsonPath("$.publisher").value("ABC Publishers"));
        mvc.perform(get("/api/books/" + joy + "/related")).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].id", org.hamcrest.Matchers.not(hasItem((int) joy))));
        mvc.perform(get("/api/books/9999")).andExpect(status().isNotFound());
    }

    @Test
    void reviewsUpdateRating() throws Exception {
        long id = idOf("The Art of Focus");
        mvc.perform(post("/api/books/" + id + "/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"comment\":\"Useful\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.reviewer").value("Tamil"));
        mvc.perform(get("/api/books/" + id)).andExpect(jsonPath("$.rating").value(4.0))
                .andExpect(jsonPath("$.reviewCount").value(1));
        mvc.perform(post("/api/books/" + id + "/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6,\"comment\":\"x\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/books/" + id + "/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"" + "x".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cartAndWishlist() throws Exception {
        long joy = idOf("Joy of Minimalism");
        long path = idOf("The Path to Success");
        mvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + joy + ",\"quantity\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + path + ",\"quantity\":1}"))
                .andExpect(jsonPath("$.itemCount").value(2)).andExpect(jsonPath("$.subtotal").value(508.0));
        mvc.perform(put("/api/cart/items/" + joy).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(jsonPath("$.itemCount").value(3));
        mvc.perform(put("/api/cart/items/" + joy).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":999}"))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/cart/items/" + joy)).andExpect(jsonPath("$.itemCount").value(1));

        mvc.perform(put("/api/wishlist/" + joy)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(put("/api/wishlist/" + joy)).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(delete("/api/wishlist/" + joy)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void checkoutPaymentAndOrderHistory() throws Exception {
        long joy = idOf("Joy of Minimalism");
        long path = idOf("The Path to Success");
        for (long id : new long[] {joy, path}) {
            mvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"bookId\":" + id + ",\"quantity\":1}")).andExpect(status().isCreated());
        }

        mvc.perform(post("/api/checkout/summary").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"couponCode\":\"welcome100\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(508.0))
                .andExpect(jsonPath("$.tax").value(60.96))
                .andExpect(jsonPath("$.deliveryCharge").value(0.0))
                .andExpect(jsonPath("$.discount").value(100.0))
                .andExpect(jsonPath("$.total").value(468.96));
        mvc.perform(post("/api/checkout/summary").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"couponCode\":\"NOPE\"}"))
                .andExpect(status().isBadRequest());

        long addressId = json.readTree(mvc.perform(get("/api/users/me/addresses")).andReturn().getResponse()
                .getContentAsString()).get(0).get("id").asLong();
        long orderId = json.readTree(mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + addressId + ",\"couponCode\":\"WELCOME100\","
                                + "\"giftPointsToRedeem\":50}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.pricing.total").value(418.96))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/orders/" + orderId + "/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(DECLINED_CARD))
                .andExpect(status().isPaymentRequired()).andExpect(jsonPath("$.status").value("FAILED"));
        mvc.perform(get("/api/orders/" + orderId)).andExpect(jsonPath("$.status").value("PENDING_PAYMENT"));
        mvc.perform(get("/api/cart")).andExpect(jsonPath("$.itemCount").value(2));

        mvc.perform(post("/api/orders/" + orderId + "/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"CREDIT_CARD\",\"cardNumber\":\"1234\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/orders/" + orderId + "/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(GOOD_CARD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.order.items", hasSize(2)))
                .andExpect(jsonPath("$.transactionRef").exists());
        mvc.perform(post("/api/orders/" + orderId + "/payments").contentType(MediaType.APPLICATION_JSON)
                        .content(GOOD_CARD))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/cart")).andExpect(jsonPath("$.itemCount").value(0));
        // 100 points - 50 redeemed + 4 earned (floor(418.96 / 100))
        mvc.perform(get("/api/users/me")).andExpect(jsonPath("$.giftPoints").value(54));
        mvc.perform(get("/api/books/" + joy)).andExpect(jsonPath("$.soldCount").value(146));

        mvc.perform(get("/api/orders")).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PAID"));
        mvc.perform(get("/api/orders/buy-again")).andExpect(jsonPath("$[*].title",
                org.hamcrest.Matchers.containsInAnyOrder("Joy of Minimalism", "The Path to Success")));

        // recommendations are now driven by the purchased (Self-help) category
        mvc.perform(get("/api/books/home")).andExpect(jsonPath("$.recommended[*].title",
                org.hamcrest.Matchers.not(hasItem("Joy of Minimalism"))))
                .andExpect(jsonPath("$.recommended[0].categories", hasItem("Self-help")));

        mvc.perform(post("/api/orders/" + orderId + "/buy-again")).andExpect(status().isNoContent());
        mvc.perform(get("/api/cart")).andExpect(jsonPath("$.itemCount").value(2));

        mvc.perform(get("/api/orders/9999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).header("X-User-Id", 2)
                        .content("{\"addressId\":" + addressId + "}"))
                .andExpect(status().isBadRequest()); // user 2 has an empty cart
    }

    @Test
    void newAddressCanBeSavedDuringOrderAndUpiPaymentWorks() throws Exception {
        long id = idOf("The Vanishing House");
        mvc.perform(post("/api/cart/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookId\":" + id + ",\"quantity\":1}")).andExpect(status().isCreated());
        String address = """
                {"firstName":"A","lastName":"B","addressLine1":"1 Street","city":"Chennai","pin":"600001",
                 "state":"TN","country":"India","email":"a@b.com","phoneCode":"+91","phone":"9999999999"}
                """;
        long orderId = json.readTree(mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"address\":" + address + ",\"saveAddress\":true}"))
                .andExpect(status().isCreated())
                // Rs 99 + 12% tax + Rs 40 delivery (below the free-delivery threshold)
                .andExpect(jsonPath("$.pricing.deliveryCharge").value(40.0))
                .andExpect(jsonPath("$.pricing.total").value(150.88))
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get("/api/users/me/addresses")).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(post("/api/orders/" + orderId + "/payments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"method\":\"UPI\",\"upiId\":\"tamil@okbank\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUCCESS"));
        // e-books are not stock limited
        mvc.perform(get("/api/books/" + id)).andExpect(jsonPath("$.inStock").value(true));
    }

    @Test
    void invalidAddressIsRejected() throws Exception {
        mvc.perform(post("/api/users/me/addresses").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"A\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
    }
}
