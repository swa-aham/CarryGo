package com.carrygo.service;

import com.carrygo.dto.ApiDtos.MatchResponse;
import com.carrygo.dto.ApiDtos.PackageRequestDto;
import com.carrygo.dto.ApiDtos.PackageResponse;
import com.carrygo.entity.PackageImage;
import com.carrygo.entity.PackageRequest;
import com.carrygo.entity.Trip;
import com.carrygo.enums.OfferStatus;
import com.carrygo.enums.PackageStatus;
import com.carrygo.enums.RoleName;
import com.carrygo.enums.TripStatus;
import com.carrygo.exception.ApiException;
import com.carrygo.mapper.ApiMapper;
import com.carrygo.repository.OfferRepository;
import com.carrygo.repository.PackageImageRepository;
import com.carrygo.repository.PackageRequestRepository;
import com.carrygo.repository.TripRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PackageService {
    private final PackageRequestRepository packages;
    private final PackageImageRepository images;
    private final TripRepository trips;
    private final OfferRepository offers;
    private final CurrentUserService currentUser;
    private final ImageStorageService imageStorage;

    public PackageService(PackageRequestRepository packages, PackageImageRepository images, TripRepository trips,
                          OfferRepository offers, CurrentUserService currentUser, ImageStorageService imageStorage) {
        this.packages = packages;
        this.images = images;
        this.trips = trips;
        this.offers = offers;
        this.currentUser = currentUser;
        this.imageStorage = imageStorage;
    }

    @Transactional
    public PackageResponse create(PackageRequestDto request) {
        PackageRequest entity = new PackageRequest();
        entity.setSender(currentUser.requireRole(RoleName.SENDER));
        apply(entity, request);
        entity.setStatus(PackageStatus.OPEN);
        return response(packages.save(entity));
    }

    @Transactional
    public PackageResponse update(Long id, PackageRequestDto request) {
        PackageRequest entity = packages.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        currentUser.requireOwner(entity.getSender());
        if (entity.getStatus() != PackageStatus.OPEN) throw ApiException.conflict("Only packages without offers can be edited");
        apply(entity, request);
        return response(packages.save(entity));
    }

    @Transactional(readOnly = true)
    public PackageResponse get(Long id) { return response(requirePackage(id)); }

    @Transactional(readOnly = true)
    public Page<PackageResponse> list(String source, String destination, LocalDate before, Pageable pageable) {
        String normalizedSource = normalize(source);
        String normalizedDestination = normalize(destination);
        Specification<PackageRequest> filters = (root, query, criteria) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteria.equal(root.get("status"), PackageStatus.OPEN));
            if (before != null) {
                predicates.add(criteria.lessThanOrEqualTo(root.get("deliveryDeadline"), before));
            }
            if (normalizedSource != null) {
                predicates.add(criteria.equal(criteria.lower(root.get("sourceCity")),
                        normalizedSource.toLowerCase(Locale.ROOT)));
            }
            if (normalizedDestination != null) {
                predicates.add(criteria.equal(criteria.lower(root.get("destinationCity")),
                        normalizedDestination.toLowerCase(Locale.ROOT)));
            }
            return criteria.and(predicates.toArray(Predicate[]::new));
        };
        return mapPage(packages.findAll(filters, pageable));
    }

    @Transactional(readOnly = true)
    public Page<PackageResponse> mine(Pageable pageable) {
        return mapPage(packages.findBySenderIdOrderByCreatedAtDesc(currentUser.require().getId(), pageable));
    }

    @Transactional
    public PackageResponse cancel(Long id) {
        PackageRequest entity = packages.findByIdForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        currentUser.requireOwner(entity.getSender());
        if (entity.getStatus() != PackageStatus.OPEN && entity.getStatus() != PackageStatus.OFFER_RECEIVED) {
            throw ApiException.conflict("This package can no longer be cancelled");
        }
        offers.findByPackageRequestIdOrderByCreatedAtDesc(id).stream()
                .filter(offer -> offer.getStatus() == OfferStatus.PENDING)
                .forEach(offer -> offer.setStatus(OfferStatus.WITHDRAWN));
        entity.setStatus(PackageStatus.CANCELLED);
        return response(packages.save(entity));
    }

    @Transactional
    public PackageResponse uploadImage(Long packageId, MultipartFile file) {
        PackageRequest request = packages.findByIdForUpdate(packageId)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        currentUser.requireOwner(request.getSender());
        ensureImageEditable(request);
        imageStorage.upload(request, file);
        return response(request);
    }

    @Transactional
    public PackageResponse removeImage(Long packageId, Long imageId) {
        PackageRequest request = packages.findByIdForUpdate(packageId)
                .orElseThrow(() -> ApiException.notFound("Package request not found"));
        currentUser.requireOwner(request.getSender());
        PackageImage image = images.findById(imageId).orElseThrow(() -> ApiException.notFound("Package image not found"));
        if (!image.getPackageRequest().getId().equals(packageId)) throw ApiException.notFound("Package image not found");
        imageStorage.delete(image);
        return response(request);
    }

    @Transactional(readOnly = true)
    public List<MatchResponse> matches(Long packageId) {
        PackageRequest request = requirePackage(packageId);
        if (request.getStatus() != PackageStatus.OPEN && request.getStatus() != PackageStatus.OFFER_RECEIVED) return List.of();
        return trips.findMatches(TripStatus.ACTIVE, LocalDate.now(), request.getDeliveryDeadline(), request.getWeightKg(),
                        request.getSourceCity(), request.getDestinationCity()).stream()
                .map(t -> new MatchResponse(ApiMapper.trip(t), response(request))).toList();
    }

    PackageRequest requirePackage(Long id) {
        return packages.findById(id).orElseThrow(() -> ApiException.notFound("Package request not found"));
    }

    PackageResponse response(PackageRequest request) {
        return ApiMapper.packageRequest(request, images.findByPackageRequestIdOrderByDisplayOrderAsc(request.getId()));
    }

    private Page<PackageResponse> mapPage(Page<PackageRequest> page) {
        List<Long> packageIds = page.getContent().stream().map(PackageRequest::getId).toList();
        Map<Long, List<PackageImage>> imagesByPackage = packageIds.isEmpty() ? Map.of()
                : images.findForPackages(packageIds).stream()
                .collect(Collectors.groupingBy(image -> image.getPackageRequest().getId()));
        return page.map(request -> ApiMapper.packageRequest(request,
                imagesByPackage.getOrDefault(request.getId(), List.of())));
    }

    private void ensureImageEditable(PackageRequest request) {
        if (request.getStatus() != PackageStatus.OPEN) throw ApiException.conflict("Images cannot be changed after an offer is received");
    }

    private void apply(PackageRequest entity, PackageRequestDto request) {
        entity.setSourceCity(request.sourceCity().trim());
        entity.setDestinationCity(request.destinationCity().trim());
        entity.setDescription(request.description().trim());
        entity.setWeightKg(request.weightKg());
        entity.setBudget(request.budget());
        entity.setDeliveryDeadline(request.deliveryDeadline());
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
