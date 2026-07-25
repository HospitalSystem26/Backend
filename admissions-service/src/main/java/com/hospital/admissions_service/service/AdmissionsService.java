package com.hospital.admissions_service.service;

import com.hospital.admissions_service.domain.entity.Admission;
import com.hospital.admissions_service.domain.entity.Bed;
import com.hospital.admissions_service.domain.enums.AdmissionStatus;
import com.hospital.admissions_service.domain.enums.BedStatus;
import com.hospital.admissions_service.dto.*;
import com.hospital.admissions_service.exception.BedNotAvailableException;
import com.hospital.admissions_service.exception.ResourceNotFoundException;
import com.hospital.admissions_service.repository.AdmissionRepository;
import com.hospital.admissions_service.repository.BedRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdmissionsService {

    private final BedRepository bedRepository;
    private final AdmissionRepository admissionRepository;

    @Transactional(readOnly = true)
    public Page<AdmissionResponse> getAllAdmissions(AdmissionStatus status, Pageable pageable) {
        Page<Admission> page = (status != null)
                ? admissionRepository.findByStatus(status, pageable)
                : admissionRepository.findAll(pageable);
        return page.map(this::mapToAdmissionResponse);
    }

    @Transactional(readOnly = true)
    public AdmissionResponse getAdmissionById(Long id) {
        Admission admission = admissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found with ID: " + id));
        return mapToAdmissionResponse(admission);
    }

    @Transactional(readOnly = true)
    public long countByStatus(AdmissionStatus status) {
        return admissionRepository.countByStatus(status);
    }

    @Transactional
    public AdmissionResponse admitPatient(AdmitPatientRequest request) {
        log.info("Admitting patientId={} to bedId={}", request.patientId(), request.bedId());

        Bed bed = bedRepository.findById(request.bedId())
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found with ID: " + request.bedId()));

        if (bed.getStatus() != BedStatus.AVAILABLE) {
            throw new BedNotAvailableException(
                    "Bed " + bed.getBedNumber() + " in " + bed.getWard() +
                    " is currently " + bed.getStatus() + " and cannot be occupied.");
        }

        bed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(bed);

        Admission admission = Admission.builder()
                .patientId(request.patientId())
                .admittingDoctorId(request.admittingDoctorId())
                .bed(bed)
                .expectedDischargeDate(request.expectedDischargeDate())
                .status(AdmissionStatus.ADMITTED)
                .reasonForAdmission(request.reasonForAdmission())
                .notes(request.notes())
                .build();

        Admission saved = admissionRepository.save(admission);
        log.info("Admission created with ID={} for patientId={}", saved.getId(), saved.getPatientId());

        return mapToAdmissionResponse(saved);
    }

    @Transactional
    public AdmissionResponse dischargePatient(Long id, DischargeRequest request) {
        log.info("Discharging admission ID={}", id);

        Admission admission = admissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found with ID: " + id));

        if (admission.getStatus() == AdmissionStatus.DISCHARGED) {
            log.info("Admission ID={} is already discharged", id);
            return mapToAdmissionResponse(admission);
        }

        admission.setActualDischargeDate(LocalDateTime.now());
        admission.setStatus(AdmissionStatus.DISCHARGED);
        if (request != null && request.notes() != null && !request.notes().isBlank()) {
            admission.setNotes(admission.getNotes() != null
                    ? admission.getNotes() + " | Discharge notes: " + request.notes()
                    : request.notes());
        }

        Bed bed = admission.getBed();
        if (bed != null) {
            bed.setStatus(BedStatus.AVAILABLE);
            bedRepository.save(bed);
            log.info("Bed ID={} set back to AVAILABLE", bed.getId());
        }

        Admission saved = admissionRepository.save(admission);
        return mapToAdmissionResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<BedDTO> getAllBeds() {
        return bedRepository.findAll().stream()
                .map(this::mapToBedDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BedDTO> getAvailableBeds() {
        return bedRepository.findByStatus(BedStatus.AVAILABLE).stream()
                .map(this::mapToBedDTO)
                .toList();
    }

    @Transactional
    public BedDTO createBed(String ward, String bedNumber) {
        Bed bed = Bed.builder()
                .ward(ward)
                .bedNumber(bedNumber)
                .status(BedStatus.AVAILABLE)
                .build();
        Bed saved = bedRepository.save(bed);
        log.info("Created bed ID={} ({}-{})", saved.getId(), ward, bedNumber);
        return mapToBedDTO(saved);
    }

    private BedDTO mapToBedDTO(Bed bed) {
        if (bed == null) return null;
        return new BedDTO(bed.getId(), bed.getWard(), bed.getBedNumber(), bed.getStatus());
    }

    private AdmissionResponse mapToAdmissionResponse(Admission a) {
        return new AdmissionResponse(
                a.getId(),
                a.getPatientId(),
                a.getAdmittingDoctorId(),
                mapToBedDTO(a.getBed()),
                a.getAdmissionDate(),
                a.getExpectedDischargeDate(),
                a.getActualDischargeDate(),
                a.getStatus(),
                a.getReasonForAdmission(),
                a.getNotes()
        );
    }
}
