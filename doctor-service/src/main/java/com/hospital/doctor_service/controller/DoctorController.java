package com.hospital.doctor_service.controller;

import com.hospital.doctor_service.domain.enums.DoctorStatus;
import com.hospital.doctor_service.domain.enums.Specialty;
import com.hospital.doctor_service.dto.request.*;
import com.hospital.doctor_service.dto.response.*;
import com.hospital.doctor_service.security.JwtUtil;
import com.hospital.doctor_service.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/doctors")
@RequiredArgsConstructor
@Tag(name = "Doctor Service", description = "Doctor profile, availability, reviews, and AI features")
@SecurityRequirement(name = "bearerAuth")
public class DoctorController {

    private final DoctorService doctorService;
    private final JwtUtil jwtUtil;

    // ─────────────────────────────────────────────────────────────────────────
    // Profile Endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Register a new doctor (ADMIN only)")
    public ResponseEntity<ApiResponse<DoctorResponse>> createDoctor(
            @Valid @RequestBody CreateDoctorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Doctor registered successfully", doctorService.createDoctor(request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get doctor by ID (public)")
    public ResponseEntity<ApiResponse<DoctorResponse>> getDoctorById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Doctor retrieved", doctorService.getDoctorById(id)));
    }

    @GetMapping("/my-profile")
    @Operation(summary = "Get the logged-in doctor's own profile")
    public ResponseEntity<ApiResponse<DoctorResponse>> getMyProfile(
            @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        UUID userId = UUID.fromString(jwtUtil.extractUserId(token));
        return ResponseEntity.ok(ApiResponse.success("Profile retrieved", doctorService.getDoctorByUserId(userId)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update doctor profile (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<DoctorResponse>> updateDoctor(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateDoctorRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Doctor updated", doctorService.updateDoctor(id, request)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Soft-delete a doctor (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> deleteDoctor(@PathVariable UUID id) {
        doctorService.deleteDoctor(id);
        return ResponseEntity.ok(ApiResponse.success("Doctor deactivated", null));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update doctor status (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> updateStatus(
            @PathVariable UUID id,
            @RequestParam DoctorStatus status) {
        doctorService.updateDoctorStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Status updated to " + status, null));
    }

    @PostMapping(value = "/{id}/upload-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload doctor profile photo to Cloudinary")
    public ResponseEntity<ApiResponse<String>> uploadPhoto(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        String url = doctorService.uploadProfilePhoto(id, file);
        return ResponseEntity.ok(ApiResponse.success("Photo uploaded", url));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Search & Browse
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping
    @Operation(summary = "Get all active doctors with pagination (public)")
    public ResponseEntity<ApiResponse<Page<DoctorResponse>>> getAllDoctors(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "firstName") String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        return ResponseEntity.ok(ApiResponse.success("Doctors retrieved", doctorService.getAllDoctors(pageable)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search doctors by specialty or name (public)")
    public ResponseEntity<ApiResponse<Page<DoctorResponse>>> searchDoctors(
            @RequestParam(required = false) Specialty specialty,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success("Search results",
                doctorService.searchDoctors(specialty, name, pageable)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Availability
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/{id}/availability")
    @Operation(summary = "Set doctor weekly availability (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> setAvailability(
            @PathVariable UUID id,
            @Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Availability updated",
                doctorService.setAvailability(id, request)));
    }

    @GetMapping("/{id}/availability")
    @Operation(summary = "Get doctor availability (public)")
    public ResponseEntity<ApiResponse<List<AvailabilityResponse>>> getAvailability(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Availability retrieved", doctorService.getAvailability(id)));
    }

    @PostMapping("/{id}/blocked-dates")
    @Operation(summary = "Block a date (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<Void>> blockDate(
            @PathVariable UUID id,
            @Valid @RequestBody BlockedDateRequest request) {
        doctorService.blockDate(id, request);
        return ResponseEntity.ok(ApiResponse.success("Date blocked: " + request.getDate(), null));
    }

    @DeleteMapping("/{id}/blocked-dates")
    @Operation(summary = "Unblock a date (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<Void>> unblockDate(
            @PathVariable UUID id,
            @Valid @RequestBody BlockedDateRequest request) {
        doctorService.unblockDate(id, request);
        return ResponseEntity.ok(ApiResponse.success("Date unblocked: " + request.getDate(), null));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Reviews
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/{id}/reviews")
    @Operation(summary = "Submit a review (PATIENT only)")
    public ResponseEntity<ApiResponse<ReviewResponse>> addReview(
            @PathVariable UUID id,
            @Valid @RequestBody ReviewRequest request,
            @RequestHeader("Authorization") String authHeader) {
        String token = authHeader.replace("Bearer ", "");
        UUID patientId = UUID.fromString(jwtUtil.extractUserId(token));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Review submitted", doctorService.addReview(id, patientId, request)));
    }

    @GetMapping("/{id}/reviews")
    @Operation(summary = "Get doctor reviews with pagination (public)")
    public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getReviews(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("Reviews retrieved", doctorService.getReviews(id, pageable)));
    }

    @PostMapping("/{id}/reviews/{reviewId}/flag")
    @Operation(summary = "Flag a review (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<Void>> flagReview(
            @PathVariable UUID id,
            @PathVariable UUID reviewId,
            @RequestParam String reason) {
        doctorService.flagReview(reviewId, reason);
        return ResponseEntity.ok(ApiResponse.success("Review flagged", null));
    }

    @DeleteMapping("/{id}/reviews/{reviewId}")
    @Operation(summary = "Delete a review (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> deleteReview(
            @PathVariable UUID id,
            @PathVariable UUID reviewId) {
        doctorService.deleteReview(reviewId);
        return ResponseEntity.ok(ApiResponse.success("Review deleted", null));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping("/{id}/ai/generate-bio")
    @Operation(summary = "AI: Generate professional doctor bio using Groq (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<String>> generateBio(@PathVariable UUID id) {
        String bio = doctorService.generateBio(id);
        return ResponseEntity.ok(ApiResponse.success("Bio generated successfully", bio));
    }

    @PostMapping("/ai/extract-cv")
    @Operation(summary = "AI: Extract doctor info from CV text using Groq (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<Map<String, String>>> extractFromCv(
            @Valid @RequestBody CvExtractRequest request) {
        return ResponseEntity.ok(ApiResponse.success("CV info extracted", doctorService.extractFromCv(request.getCvText())));
    }

    @GetMapping("/recommend")
    @Operation(summary = "AI: Recommend doctor specialty based on patient symptoms (public)")
    public ResponseEntity<ApiResponse<Object>> recommendBySymptoms(@RequestParam String symptoms) {
        String result = doctorService.recommendDoctorBySymptoms(symptoms);
        return ResponseEntity.ok(ApiResponse.success("Recommendation ready", result));
    }
}
