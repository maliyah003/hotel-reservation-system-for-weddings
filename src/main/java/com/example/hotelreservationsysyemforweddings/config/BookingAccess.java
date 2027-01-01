package com.example.hotelreservationsysyemforweddings.config;

import com.example.hotelreservationsysyemforweddings.repository.BookingRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Decides who may open or change a booking: hotel staff, or the customer who made it. */
@Component
public class BookingAccess {

    private final BookingRepository bookingRepository;

    public BookingAccess(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public boolean allowed(Long bookingId, Authentication authentication) {
        boolean isCustomer = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));
        return !isCustomer || bookingRepository.existsByIdAndCustomerEmail(bookingId, authentication.getName());
    }
}
