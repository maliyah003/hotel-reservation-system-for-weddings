package com.example.hotelreservationsysyemforweddings.service;

import com.example.hotelreservationsysyemforweddings.model.*;
import com.example.hotelreservationsysyemforweddings.model.dto.BookingRequestDTO;
import com.example.hotelreservationsysyemforweddings.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

@Service
public class BookingService {

    private static final String ALREADY_BOOKED = "The selected date and ballroom is already booked by another party.";

    @Autowired private BookingRepository bookingRepository;
    @Autowired private BallroomRepository ballroomRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private WeddingPackageRepository weddingPackageRepository;
    @Autowired private VendorRepository vendorRepository; // Added

    public boolean isBallroomAvailable(Long ballroomId, LocalDate date) {
        return !bookingRepository.existsByBallroomIdAndBookingDate(ballroomId, date);
    }

    public List<Ballroom> getAllBallrooms() {
        return ballroomRepository.findAll();
    }

    // START OF MODIFICATION
    @Transactional
    public Booking createBooking(BookingRequestDTO bookingRequest, String customerEmail) {
        // Take the lock before reading anything else, so the check below sees every finished booking.
        Ballroom ballroom = lockBallroom(bookingRequest.getBallroomId());
        if (bookingRepository.existsByBallroomIdAndBookingDate(ballroom.getId(), bookingRequest.getBookingDate())) {
            throw new IllegalStateException(ALREADY_BOOKED);
        }
        Customer customer = customerRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Customer not found. Please log in again."));
        WeddingPackage weddingPackage = weddingPackageRepository.findById(bookingRequest.getWeddingPackageId())
                .orElseThrow(() -> new NoSuchElementException("Wedding Package not found with id: " + bookingRequest.getWeddingPackageId()));

        Set<Long> vendorIds = uniqueIds(bookingRequest.getVendorIds());
        Set<Vendor> selectedVendors = new HashSet<>(vendorRepository.findAllById(vendorIds));
        if (selectedVendors.size() != vendorIds.size()) {
            throw new NoSuchElementException("A selected vendor is no longer available.");
        }

        double totalPrice = calculateTotal(weddingPackage, uniqueIds(bookingRequest.getAddonIds()), selectedVendors);
        Double shownPrice = bookingRequest.getTotalPrice();
        if (shownPrice != null && Math.abs(shownPrice - totalPrice) >= 0.01) {
            throw new IllegalStateException("The price doesn't match our current prices. Please refresh the page and try again.");
        }

        Booking newBooking = new Booking();
        newBooking.setCustomer(customer);
        newBooking.setBallroom(ballroom);
        newBooking.setWeddingPackage(weddingPackage);
        newBooking.setBookingDate(bookingRequest.getBookingDate());
        newBooking.setTotalPrice(totalPrice);
        newBooking.setVendors(selectedVendors);

        return bookingRepository.save(newBooking);
    }
    // END OF MODIFICATION

    public List<Booking> getAllBookings() {
        return bookingRepository.findAll();
    }

    public void deleteBooking(Long id) {
        bookingRepository.deleteById(id);
    }

    public List<Booking> findBookingsByCustomer(Customer customer) {
        return bookingRepository.findAllByCustomer(customer);
    }

    @Transactional
    public Optional<Booking> updateBooking(Long bookingId, LocalDate newDate, Long newBallroomId) {
        Ballroom newBallroom = lockBallroom(newBallroomId);
        Optional<Booking> optionalBooking = bookingRepository.findById(bookingId);
        if (optionalBooking.isEmpty()) {
            return Optional.empty();
        }

        if (bookingRepository.existsByBallroomIdAndBookingDateAndIdNot(newBallroomId, newDate, bookingId)) {
            throw new IllegalStateException(ALREADY_BOOKED);
        }
        Booking bookingToUpdate = optionalBooking.get();
        if (!newDate.equals(bookingToUpdate.getBookingDate()) && !newDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Booking date must be in the future");
        }
        bookingToUpdate.setBookingDate(newDate);
        bookingToUpdate.setBallroom(newBallroom);

        return Optional.of(bookingRepository.save(bookingToUpdate));
    }

    private Ballroom lockBallroom(Long ballroomId) {
        return ballroomRepository.findByIdForBooking(ballroomId)
                .orElseThrow(() -> new NoSuchElementException("Ballroom not found with id: " + ballroomId));
    }

    private double calculateTotal(WeddingPackage weddingPackage, Set<Long> addonIds, Set<Vendor> vendors) {
        List<OptionalService> addons = weddingPackage.getOptionalServices().stream()
                .filter(addon -> addonIds.contains(addon.getId()))
                .toList();
        if (addons.size() != addonIds.size()) {
            throw new NoSuchElementException("A selected add-on is no longer available.");
        }
        return weddingPackage.getPrice()
                + addons.stream().mapToDouble(OptionalService::getPrice).sum()
                + vendors.stream().mapToDouble(Vendor::getPrice).sum();
    }

    private static Set<Long> uniqueIds(List<Long> ids) {
        return ids == null ? Set.of() : new HashSet<>(ids);
    }
}
