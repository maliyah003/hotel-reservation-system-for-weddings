package com.example.hotelreservationsysyemforweddings.controller;

import com.example.hotelreservationsysyemforweddings.model.Vendor;
import com.example.hotelreservationsysyemforweddings.model.VendorCategory;
import com.example.hotelreservationsysyemforweddings.repository.VendorCategoryRepository;
import com.example.hotelreservationsysyemforweddings.repository.VendorRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map; // Import Map

@RestController
@RequestMapping("/api/vendors")
public class VendorController {

    @Autowired
    private VendorRepository vendorRepository;

    @Autowired
    private VendorCategoryRepository vendorCategoryRepository;

    @GetMapping
    public List<VendorCategory> getAllCategoriesWithVendors() {
        return vendorCategoryRepository.findAll();
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public VendorCategory createCategory(@RequestBody VendorCategory category) {
        if(vendorCategoryRepository.findByName(category.getName()).isEmpty()) {
            return vendorCategoryRepository.save(category);
        }
        return category;
    }

    // START OF MODIFICATION
    @PostMapping
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public ResponseEntity<?> createVendor(@RequestBody Vendor vendor) {
        if (vendor.getPrice() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vendor price must be a positive value."));
        }
        Vendor savedVendor = vendorRepository.save(vendor);
        return ResponseEntity.ok(savedVendor);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public ResponseEntity<?> updateVendor(@PathVariable Long id, @RequestBody Vendor vendorDetails) {
        if (vendorDetails.getPrice() <= 0) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vendor price must be a positive value."));
        }
        return vendorRepository.findById(id)
                .map(vendor -> {
                    vendor.setName(vendorDetails.getName());
                    vendor.setPrice(vendorDetails.getPrice());
                    vendor.setContactInfo(vendorDetails.getContactInfo());
                    vendor.setCategory(vendorDetails.getCategory());
                    return ResponseEntity.ok(vendorRepository.save(vendor));
                }).orElse(ResponseEntity.notFound().build());
    }
    // END OF MODIFICATION

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('COORDINATOR', 'HOTEL_MANAGER', 'IT_OFFICER')")
    public ResponseEntity<?> deleteVendor(@PathVariable Long id) {
        if (!vendorRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        vendorRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}