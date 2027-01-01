// src/main/java/com/example/hotelreservationsysyemforweddings/controller/ItineraryController.java
package com.example.hotelreservationsysyemforweddings.controller;

import com.example.hotelreservationsysyemforweddings.model.Itinerary;
import com.example.hotelreservationsysyemforweddings.model.ItineraryItem;
import com.example.hotelreservationsysyemforweddings.model.Booking;
import com.example.hotelreservationsysyemforweddings.repository.BookingRepository;
import com.example.hotelreservationsysyemforweddings.repository.ItineraryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class ItineraryController {

    @Autowired
    private ItineraryRepository itineraryRepository;
    @Autowired
    private BookingRepository bookingRepository;

    @GetMapping("/bookings/{bookingId}/itinerary")
    @PreAuthorize("@bookingAccess.allowed(#bookingId, authentication)")
    public ResponseEntity<Itinerary> getItineraryByBookingId(@PathVariable Long bookingId) {
        return itineraryRepository.findByBookingId(bookingId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/bookings/{bookingId}/itinerary")
    @Transactional
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public ResponseEntity<Itinerary> createOrUpdateItinerary(@PathVariable Long bookingId, @RequestBody List<ItineraryItem> items) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Booking not found with id: " + bookingId));

        Itinerary itinerary = itineraryRepository.findByBookingId(bookingId)
                .orElse(new Itinerary());

        itinerary.setBooking(booking);
        itinerary.getItems().clear();

        for (ItineraryItem item : items) {
            item.setItinerary(itinerary);
            itinerary.getItems().add(item);
        }

        Itinerary savedItinerary = itineraryRepository.save(itinerary);
        return ResponseEntity.ok(savedItinerary);
    }

    @DeleteMapping("/bookings/{bookingId}/itinerary")
    @Transactional
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public ResponseEntity<?> deleteItinerary(@PathVariable Long bookingId) {
        Itinerary itinerary = itineraryRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new NoSuchElementException("Itinerary not found for booking id: " + bookingId));
        itineraryRepository.delete(itinerary);
        return ResponseEntity.ok().build();
    }
}