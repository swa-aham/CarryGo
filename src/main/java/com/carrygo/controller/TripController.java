package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.MatchResponse;
import com.carrygo.dto.ApiDtos.TripRequest;
import com.carrygo.dto.ApiDtos.TripResponse;
import com.carrygo.service.TripService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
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
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {
    private final TripService trips;
    public TripController(TripService trips) { this.trips = trips; }
    @GetMapping
    public org.springframework.data.domain.Page<TripResponse> list(@RequestParam(required = false) String source,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @PageableDefault(size = 20, sort = "departureDate", direction = Sort.Direction.ASC) Pageable pageable) {
        return trips.list(source, destination, from, pageable);
    }
    @GetMapping("/mine")
    public org.springframework.data.domain.Page<TripResponse> mine(
            @PageableDefault(size = 20, sort = "departureDate", direction = Sort.Direction.ASC) Pageable pageable) {
        return trips.mine(pageable);
    }
    @PostMapping
    public ResponseEntity<TripResponse> create(@Valid @RequestBody TripRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(trips.create(request));
    }
    @GetMapping("/{id}")
    public TripResponse get(@PathVariable Long id) { return trips.get(id); }
    @PutMapping("/{id}")
    public TripResponse update(@PathVariable Long id, @Valid @RequestBody TripRequest request) { return trips.update(id, request); }
    @DeleteMapping("/{id}")
    public TripResponse cancel(@PathVariable Long id) { return trips.cancel(id); }
    @GetMapping("/{id}/matches")
    public List<MatchResponse> matches(@PathVariable Long id) { return trips.matches(id); }
}
