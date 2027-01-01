package com.example.hotelreservationsysyemforweddings.controller;

import com.example.hotelreservationsysyemforweddings.model.WeddingPackage;
import com.example.hotelreservationsysyemforweddings.service.WeddingPackageService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/packages")
public class WeddingPackageController {

    @Autowired
    private WeddingPackageService weddingPackageService;

    @GetMapping
    public List<WeddingPackage> getAllPackages() {
        return weddingPackageService.getAllPackages();
    }

    @PostMapping
    public WeddingPackage createPackage(@Valid @RequestBody WeddingPackage weddingPackage) {
        return weddingPackageService.createPackage(weddingPackage);
    }

    @PutMapping("/{id}")
    public ResponseEntity<WeddingPackage> updatePackage(@PathVariable Long id, @Valid @RequestBody WeddingPackage packageDetails) {
        return weddingPackageService.updatePackage(id, packageDetails)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePackage(@PathVariable Long id) {
        weddingPackageService.deletePackage(id);
        return ResponseEntity.ok().build();
    }
}