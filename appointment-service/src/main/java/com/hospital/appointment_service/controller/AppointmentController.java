package com.hospital.appointment_service.controller;

import com.hospital.appointment_service.dto.request.*;
import com.hospital.appointment_service.dto.response.*;
import com.hospital.appointment_service.security.JwtUtil;
import com.hospital.appointment_service.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointment Service", description = "Appointment booking, scheduling, and AI-powered triage")
@SecurityRequirement(name = "bearerAuth")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final JwtUtil jwtUtil;

    // ─────────────────────────────────────────────────────────────────────────
    // Booking
    // ─────────────────────────────────────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Book an appointment (PATIENT or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> bookAppointment(
            @Valid @RequestBody BookAppointmentRequest request,
            @RequestHeader("Authorization") String authHeader) {

        String token     = authHeader.replace("Bearer ", "");
        UUID patientId   = UUID.fromString(jwtUtil.extractUserId(token));
        String name      = jwtUtil.extractUsername(token);
        String email     = jwtUtil.extractSubject(token);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.success("Appointment booked successfully",
                        appointmentService.bookAppointment(patientId, name, email, request)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get appointment by ID")
    public ResponseEntity<ApiResponse<AppointmentResponse>> getAppointmentById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Appointment retrieved",
                appointmentService.getAppointmentById(id)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Patient endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/my-appointments")
    @Operation(summary = "Get logged-in patient's appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getMyAppointments(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        UUID patientId = UUID.fromString(jwtUtil.extractUserId(authHeader.replace("Bearer ", "")));
        Pageable pageable = PageRequest.of(page, size, Sort.by("appointmentDate").descending());
        return ResponseEntity.ok(ApiResponse.success("Appointments retrieved",
                appointmentService.getPatientAppointments(patientId, pageable)));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an appointment (PATIENT within 24h window, DOCTOR or ADMIN anytime)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> cancelAppointment(
            @PathVariable UUID id,
            @Valid @RequestBody CancelRequest request,
            @RequestHeader("Authorization") String authHeader) {

        String token      = authHeader.replace("Bearer ", "");
        UUID requesterId  = UUID.fromString(jwtUtil.extractUserId(token));
        String role       = jwtUtil.extractRole(token);

        return ResponseEntity.ok(ApiResponse.success("Appointment cancelled",
                appointmentService.cancelAppointment(id, requesterId, role, request)));
    }

    @PostMapping("/{id}/reschedule")
    @Operation(summary = "Reschedule an appointment (PATIENT or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> rescheduleAppointment(
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleRequest request,
            @RequestHeader("Authorization") String authHeader) {

        UUID requesterId = UUID.fromString(jwtUtil.extractUserId(authHeader.replace("Bearer ", "")));
        return ResponseEntity.ok(ApiResponse.success("Appointment rescheduled",
                appointmentService.rescheduleAppointment(id, requesterId, request)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Doctor endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/doctor/my-appointments")
    @Operation(summary = "Get logged-in doctor's appointments")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getDoctorAppointments(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        UUID doctorId = UUID.fromString(jwtUtil.extractUserId(authHeader.replace("Bearer ", "")));
        Pageable pageable = PageRequest.of(page, size, Sort.by("appointmentDate").ascending());
        return ResponseEntity.ok(ApiResponse.success("Doctor appointments retrieved",
                appointmentService.getDoctorAppointments(doctorId, pageable)));
    }

    @PatchMapping("/{id}/confirm")
    @Operation(summary = "Confirm an appointment (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> confirmAppointment(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Appointment confirmed",
                appointmentService.confirmAppointment(id)));
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Mark appointment as completed (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> completeAppointment(
            @PathVariable UUID id,
            @RequestHeader("Authorization") String authHeader) {
        return ResponseEntity.ok(ApiResponse.success("Appointment completed — invoice generation triggered",
                appointmentService.completeAppointment(id, authHeader)));
    }

    @PatchMapping("/{id}/no-show")
    @Operation(summary = "Mark patient as no-show (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> markNoShow(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Marked as no-show",
                appointmentService.markNoShow(id)));
    }

    @PostMapping("/{id}/notes")
    @Operation(summary = "Add consultation notes (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> addNotes(
            @PathVariable UUID id,
            @Valid @RequestBody NotesRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Notes saved",
                appointmentService.addNotes(id, request)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Slots
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/slots")
    @Operation(summary = "Get available slots for a doctor on a date (public)")
    public ResponseEntity<ApiResponse<List<SlotResponse>>> getAvailableSlots(
            @RequestParam UUID doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success("Available slots retrieved",
                appointmentService.getAvailableSlots(doctorId, date)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Admin
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/admin/all")
    @Operation(summary = "Get all appointments (ADMIN only)")
    public ResponseEntity<ApiResponse<Page<AppointmentResponse>>> getAllAppointments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.success("All appointments retrieved",
                appointmentService.getAllAppointments(pageable)));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // AI Endpoints
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/ai/triage")
    @Operation(summary = "AI: Symptom triage - get recommended specialty and urgency (public)")
    public ResponseEntity<ApiResponse<Object>> triageSymptoms(@RequestParam String symptoms) {
        return ResponseEntity.ok(ApiResponse.success("Triage complete",
                appointmentService.triageSymptoms(symptoms)));
    }

    @GetMapping("/ai/suggest-slots")
    @Operation(summary = "AI: Smart slot suggestions based on patient reason (authenticated)")
    public ResponseEntity<ApiResponse<Object>> suggestSlots(
            @RequestParam UUID doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam String reason) {
        return ResponseEntity.ok(ApiResponse.success("Slot suggestions ready",
                appointmentService.suggestSlots(doctorId, date, reason)));
    }

    @PostMapping("/{id}/ai/generate-summary")
    @Operation(summary = "AI: Generate clinical summary from doctor notes (DOCTOR or ADMIN)")
    public ResponseEntity<ApiResponse<String>> generateSummary(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success("Summary generation started",
                appointmentService.generateAiSummary(id)));
    }
}
