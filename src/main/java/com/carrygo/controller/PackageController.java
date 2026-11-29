package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.MatchResponse;
import com.carrygo.dto.ApiDtos.OfferRequest;
import com.carrygo.dto.ApiDtos.OfferResponse;
import com.carrygo.dto.ApiDtos.PackageRequestDto;
import com.carrygo.dto.ApiDtos.PackageResponse;
import com.carrygo.service.OfferService;
import com.carrygo.service.PackageService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/packages")
public class PackageController {
    private final PackageService packages;
    private final OfferService offers;
    public PackageController(PackageService packages, OfferService offers) { this.packages = packages; this.offers = offers; }
    @GetMapping
    public org.springframework.data.domain.Page<PackageResponse> list(@RequestParam(required = false) String source,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate before,
            @PageableDefault(size = 20, sort = "deliveryDeadline", direction = Sort.Direction.ASC) Pageable pageable) {
        return packages.list(source, destination, before, pageable);
    }
    @GetMapping("/mine")
    public org.springframework.data.domain.Page<PackageResponse> mine(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return packages.mine(pageable);
    }

    @PostMapping
    public ResponseEntity<PackageResponse> create(@Valid @RequestBody PackageRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(packages.create(request));
    }
    @GetMapping("/{id}")
    public PackageResponse get(@PathVariable Long id) { return packages.get(id); }
    @PutMapping("/{id}")
    public PackageResponse update(@PathVariable Long id, @Valid @RequestBody PackageRequestDto request) { return packages.update(id, request); }
    @DeleteMapping("/{id}")
    public PackageResponse cancel(@PathVariable Long id) { return packages.cancel(id); }
    @GetMapping("/{id}/matches")
    public List<MatchResponse> matches(@PathVariable Long id) { return packages.matches(id); }
    @GetMapping("/{id}/offers")
    public List<OfferResponse> offers(@PathVariable Long id) { return offers.forPackage(id); }
    @PostMapping("/{id}/offers")
    public ResponseEntity<OfferResponse> makeOffer(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offers.create(id, request));
    }
    @PostMapping(value = "/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public PackageResponse uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return packages.uploadImage(id, file);
    }
    @DeleteMapping("/{id}/images/{imageId}")
    public PackageResponse removeImage(@PathVariable Long id, @PathVariable Long imageId) {
        return packages.removeImage(id, imageId);
    }
}
