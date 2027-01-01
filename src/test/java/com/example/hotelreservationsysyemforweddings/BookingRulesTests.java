package com.example.hotelreservationsysyemforweddings;

import com.example.hotelreservationsysyemforweddings.model.*;
import com.example.hotelreservationsysyemforweddings.model.dto.BookingRequestDTO;
import com.example.hotelreservationsysyemforweddings.repository.*;
import com.example.hotelreservationsysyemforweddings.service.BookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class BookingRulesTests {

    private static final LocalDate DATE = LocalDate.now().plusMonths(6);

    @Autowired private MockMvc mvc;
    @Autowired private BookingService bookingService;
    @Autowired private BookingRepository bookings;
    @Autowired private BallroomRepository ballrooms;
    @Autowired private WeddingPackageRepository packages;
    @Autowired private CustomerRepository customers;
    @Autowired private VendorRepository vendors;
    @Autowired private VendorCategoryRepository categories;

    private Long ballroomId, otherBallroomId, packageId, addonId, vendorId;

    @BeforeEach
    void setUp() {
        bookings.deleteAll(); ballrooms.deleteAll(); packages.deleteAll();
        vendors.deleteAll(); categories.deleteAll(); customers.deleteAll();
        ballroomId = ballroom("Grand"); otherBallroomId = ballroom("Garden");
        OptionalService addon = new OptionalService(); addon.setName("Live band"); addon.setPrice(50000);
        WeddingPackage gold = new WeddingPackage(); gold.setName("Gold"); gold.setPrice(500000);
        addon.setWeddingPackage(gold); gold.getOptionalServices().add(addon);
        gold = packages.save(gold); packageId = gold.getId(); addonId = gold.getOptionalServices().get(0).getId();
        VendorCategory photos = new VendorCategory(); photos.setName("Photography"); photos = categories.save(photos);
        Vendor vendor = new Vendor(); vendor.setName("Photographer"); vendor.setPrice(20000); vendor.setCategory(photos);
        vendorId = vendors.save(vendor).getId();
        for (String name : List.of("amy", "ben")) {
            Customer customer = new Customer(); customer.setName(name); customer.setEmail(name + "@example.com");
            customer.setPassword("Example123"); customers.save(customer);
        }
    }

    private Long ballroom(String name) {
        Ballroom ballroom = new Ballroom(); ballroom.setName(name);
        return ballrooms.save(ballroom).getId();
    }

    private static RequestPostProcessor customer(String name) { return user(name + "@example.com").roles("CUSTOMER"); }
    private static RequestPostProcessor staff(String role) { return user("staff@hotel.com").roles(role); }

    private MockHttpServletRequestBuilder book(Long room, LocalDate date, String total, String vendorIds, String addonIds) {
        return post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(String.format(
                "{\"ballroomId\":%d,\"weddingPackageId\":%d,\"bookingDate\":\"%s\",\"totalPrice\":%s,\"vendorIds\":%s,\"addonIds\":%s}",
                room, packageId, date, total, vendorIds, addonIds));
    }

    private MockHttpServletRequestBuilder move(Long id, LocalDate date, Long room) {
        return put("/api/bookings/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingDate\":\"" + date + "\",\"ballroomId\":\"" + room + "\"}");
    }

    private Long booked(String name, Long room) throws Exception {
        mvc.perform(book(room, DATE, "500000", "[]", "[]").with(customer(name))).andExpect(status().isOk());
        return bookings.findAll().stream().filter(b -> b.getBallroom().getId().equals(room)).findFirst().orElseThrow().getId();
    }

    @Test
    void visitorsCanSeeVenuesAndCheckDates() throws Exception {
        mvc.perform(get("/api/ballrooms")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/packages")).andExpect(status().isOk());
        mvc.perform(post("/api/bookings/check-availability").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ballroomId\":\"" + ballroomId + "\",\"date\":\"" + DATE + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.isAvailable").value(true));
    }

    @Test
    void sameBallroomAndDateCannotBeBookedTwice() throws Exception {
        booked("amy", ballroomId);
        mvc.perform(book(ballroomId, DATE, "500000", "[]", "[]").with(customer("ben"))).andExpect(status().isConflict());
        mvc.perform(book(otherBallroomId, DATE, "500000", "[]", "[]").with(customer("ben"))).andExpect(status().isOk());
        assertEquals(2, bookings.count());
    }

    @Test
    void onlyOneOfManySimultaneousBookingsWins() throws Exception {
        BookingRequestDTO request = new BookingRequestDTO();
        request.setBallroomId(ballroomId); request.setWeddingPackageId(packageId); request.setBookingDate(DATE);
        int people = 8;
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger refused = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(people);
        List<Future<?>> attempts = new ArrayList<>();
        for (int i = 0; i < people; i++) {
            String email = (i % 2 == 0 ? "amy" : "ben") + "@example.com";
            attempts.add(pool.submit(() -> {
                start.await();
                try { bookingService.createBooking(request, email); }
                catch (IllegalStateException e) { refused.incrementAndGet(); }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> attempt : attempts) attempt.get(20, TimeUnit.SECONDS);
        pool.shutdown();
        assertEquals(1, bookings.count());
        assertEquals(people - 1, refused.get());
    }

    @Test
    void serverWorksOutThePrice() throws Exception {
        String vendor = "[" + vendorId + "]", addon = "[" + addonId + "]";
        mvc.perform(book(ballroomId, DATE, "1", vendor, addon).with(customer("amy"))).andExpect(status().isConflict());
        mvc.perform(book(ballroomId, DATE, "500000", "[]", "[999999]").with(customer("amy"))).andExpect(status().isBadRequest());
        mvc.perform(book(ballroomId, DATE, "500000", "[999999]", "[]").with(customer("amy"))).andExpect(status().isBadRequest());
        assertEquals(0, bookings.count());
        mvc.perform(book(ballroomId, DATE, "570000", vendor, addon).with(customer("amy")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalPrice").value(570000.0));
    }

    @Test
    void customersCanOnlyTouchTheirOwnBookings() throws Exception {
        Long id = booked("amy", ballroomId);
        mvc.perform(get("/api/bookings").with(customer("ben"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/bookings/" + id + "/itinerary").with(customer("ben"))).andExpect(status().isForbidden());
        mvc.perform(move(id, DATE.plusDays(1), ballroomId).with(customer("ben"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/bookings/" + id).with(customer("ben"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/bookings/" + id + "/itinerary").with(customer("amy"))).andExpect(status().isNotFound());
        mvc.perform(move(id, DATE.plusDays(1), ballroomId).with(customer("amy"))).andExpect(status().isOk());
        mvc.perform(delete("/api/bookings/" + id).with(customer("amy"))).andExpect(status().isOk());
        assertEquals(0, bookings.count());
    }

    @Test
    void movingABookingFollowsTheSameRules() throws Exception {
        Long id = booked("amy", ballroomId);
        booked("ben", otherBallroomId);
        mvc.perform(move(id, DATE, otherBallroomId).with(customer("amy"))).andExpect(status().isConflict());
        mvc.perform(move(id, LocalDate.now().minusDays(1), ballroomId).with(customer("amy"))).andExpect(status().isBadRequest());
        mvc.perform(move(id, DATE, ballroomId).with(customer("amy"))).andExpect(status().isOk());
    }

    @Test
    void staffCanManageBookings() throws Exception {
        Long id = booked("amy", ballroomId);
        mvc.perform(get("/api/bookings").with(staff("RECEPTIONIST"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(move(id, DATE.plusDays(2), ballroomId).with(staff("RECEPTIONIST"))).andExpect(status().isOk());
        mvc.perform(delete("/api/bookings/" + id).with(staff("RECEPTIONIST"))).andExpect(status().isOk());
    }

    @Test
    void onlySeniorStaffCanChangeVenuesAndPackages() throws Exception {
        for (String path : List.of("/api/ballrooms", "/api/packages")) {
            String body = "{\"name\":\"New\",\"price\":10}";
            Long id = path.endsWith("ballrooms") ? otherBallroomId : packageId;
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().is3xxRedirection());
            for (RequestPostProcessor who : List.of(customer("amy"), staff("RECEPTIONIST"))) {
                mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body).with(who)).andExpect(status().isForbidden());
                mvc.perform(put(path + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body).with(who)).andExpect(status().isForbidden());
                mvc.perform(delete(path + "/" + id).with(who)).andExpect(status().isForbidden());
            }
            mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body).with(staff("COORDINATOR"))).andExpect(status().isOk());
            mvc.perform(delete(path + "/" + id).with(staff("COORDINATOR"))).andExpect(status().isOk());
        }
    }
}
