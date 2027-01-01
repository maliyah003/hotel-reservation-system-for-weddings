package com.example.hotelreservationsysyemforweddings.repository;

import com.example.hotelreservationsysyemforweddings.model.Booking;
import com.example.hotelreservationsysyemforweddings.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    boolean existsByBallroomIdAndBookingDate(Long ballroomId, LocalDate bookingDate);

    boolean existsByBallroomIdAndBookingDateAndIdNot(Long ballroomId, LocalDate bookingDate, Long id);

    boolean existsByIdAndCustomerEmail(Long id, String email);

    // New method to find all bookings for a specific customer
    List<Booking> findAllByCustomer(Customer customer);
}

