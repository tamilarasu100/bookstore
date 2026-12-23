package com.bookworm.service;

import com.bookworm.domain.Address;
import com.bookworm.domain.AppUser;
import com.bookworm.dto.Dto.AddressDto;
import com.bookworm.dto.Dto.AddressRequest;
import com.bookworm.dto.Dto.UserDto;
import com.bookworm.exception.ApiException;
import com.bookworm.repository.AddressRepository;
import com.bookworm.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

    private final UserRepository users;
    private final AddressRepository addresses;
    private final Mapper mapper;

    public UserService(UserRepository users, AddressRepository addresses, Mapper mapper) {
        this.users = users;
        this.addresses = addresses;
        this.mapper = mapper;
    }

    public AppUser getUser(Long userId) {
        return users.findById(userId).orElseThrow(() -> ApiException.notFound("User", userId));
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        AppUser u = getUser(userId);
        return new UserDto(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getGiftPoints());
    }

    @Transactional(readOnly = true)
    public List<AddressDto> addresses(Long userId) {
        return addresses.findByUserId(userId).stream().map(mapper::toAddressDto).toList();
    }

    public AddressDto addAddress(Long userId, AddressRequest request) {
        return mapper.toAddressDto(saveAddress(getUser(userId), request));
    }

    public Address saveAddress(AppUser user, AddressRequest request) {
        Address address = new Address();
        address.setUser(user);
        address.setDetails(mapper.toShipping(request));
        return addresses.save(address);
    }

    public void deleteAddress(Long userId, Long addressId) {
        Address address = addresses.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> ApiException.notFound("Address", addressId));
        addresses.delete(address);
    }
}
