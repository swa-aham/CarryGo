package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.OfferResponse;
import com.carrygo.service.OfferService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/offers")
public class OfferController {
    private final OfferService offers;
    public OfferController(OfferService offers) { this.offers = offers; }
    @GetMapping("/mine")
    public List<OfferResponse> mine() { return offers.mine(); }
    @GetMapping("/sent")
    public List<OfferResponse> sent() { return offers.mine(); }
    @GetMapping("/received")
    public List<OfferResponse> received() { return offers.received(); }
    @GetMapping("/{id}")
    public OfferResponse get(@PathVariable Long id) { return offers.get(id); }
    @PatchMapping("/{id}/withdraw")
    public OfferResponse withdraw(@PathVariable Long id) { return offers.withdraw(id); }
    @PostMapping("/{id}/accept")
    public OfferResponse accept(@PathVariable Long id) { return offers.decide(id, true); }
    @PatchMapping("/{id}/accept")
    public OfferResponse acceptPatch(@PathVariable Long id) { return offers.decide(id, true); }
    @PostMapping("/{id}/reject")
    public OfferResponse reject(@PathVariable Long id) { return offers.decide(id, false); }
    @PatchMapping("/{id}/reject")
    public OfferResponse rejectPatch(@PathVariable Long id) { return offers.decide(id, false); }
}
