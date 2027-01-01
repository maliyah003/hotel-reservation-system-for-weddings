package com.example.hotelreservationsysyemforweddings.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import com.example.hotelreservationsysyemforweddings.model.Ballroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BallroomRepository extends JpaRepository<Ballroom, Long> {
    // Locks the ballroom until the transaction ends, so two people booking it at once are handled one after the other.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Ballroom b where b.id = :id")
    Optional<Ballroom> findByIdForBooking(@Param("id") Long id);

}
