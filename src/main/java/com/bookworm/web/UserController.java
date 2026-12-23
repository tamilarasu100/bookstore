package com.bookworm.web;

import com.bookworm.dto.Dto.AddressDto;
import com.bookworm.dto.Dto.AddressRequest;
import com.bookworm.dto.Dto.UserDto;
import com.bookworm.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The current user is identified by the X-User-Id header (default 1) until real auth is added. */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService users;

    public UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    public UserDto me(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return users.me(userId);
    }

    @GetMapping("/addresses")
    public List<AddressDto> addresses(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId) {
        return users.addresses(userId);
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressDto addAddress(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                                 @Valid @RequestBody AddressRequest request) {
        return users.addAddress(userId, request);
    }

    @DeleteMapping("/addresses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAddress(@RequestHeader(value = "X-User-Id", defaultValue = "1") Long userId,
                              @PathVariable Long id) {
        users.deleteAddress(userId, id);
    }
}
