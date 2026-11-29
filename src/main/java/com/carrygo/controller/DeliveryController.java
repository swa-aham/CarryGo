package com.carrygo.controller;

import com.carrygo.dto.ApiDtos.DeliveryResponse;
import com.carrygo.dto.ApiDtos.DeliveryHistoryResponse;
import com.carrygo.dto.ApiDtos.DeliveryStatusRequest;
import com.carrygo.service.DeliveryService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {
    private final DeliveryService deliveries;
    public DeliveryController(DeliveryService deliveries) { this.deliveries = deliveries; }
    @GetMapping("/mine")
    public List<DeliveryResponse> mine() { return deliveries.mine(); }
    @GetMapping("/{id}")
    public DeliveryResponse get(@PathVariable Long id) { return deliveries.get(id); }
    @GetMapping("/{id}/history")
    public List<DeliveryHistoryResponse> history(@PathVariable Long id) { return deliveries.history(id); }
    @PatchMapping("/{id}/status")
    public DeliveryResponse updateStatus(@PathVariable Long id, @Valid @RequestBody DeliveryStatusRequest request) {
        return deliveries.updateStatus(id, request);
    }
}
