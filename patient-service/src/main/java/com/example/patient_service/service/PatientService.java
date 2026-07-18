package com.example.patient_service.service;

import com.example.patient_service.dto.PatientDTO.PatientRequest;
import com.example.patient_service.dto.PatientDTO.PatientResponse;
import com.example.patient_service.mapper.PatientMapper;
import com.example.patient_service.repository.PatientRepository;
import com.example.patient_service.domain.entity.Patient;
import com.example.patient_service.exception.DuplicateResourceException;
import com.example.patient_service.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;


@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository repository;
    private final PatientMapper mapper; // MapStruct interface

    public PatientResponse create(PatientRequest request) {
        repository.findByContactNumber(request.contactNumber())
                .ifPresent(p -> { throw new DuplicateResourceException("Patient with this contact already exists"); });
        Patient saved = repository.save(mapper.toEntity(request));
        return mapper.toResponse(saved);
    }

    public Page<PatientResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toResponse);
    }

    public PatientResponse findById(UUID id) {
        return mapper.toResponse(getOrThrow(id));
    }

    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }

    public PatientResponse update(UUID id, PatientRequest request) {
        Patient existing = getOrThrow(id);
        mapper.updateEntityFromRequest(request, existing);
        return mapper.toResponse(repository.save(existing));
    }

    public void delete(UUID id) {
        Patient existing = getOrThrow(id);
        repository.delete(existing);
    }

    private Patient getOrThrow(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found: " + id));
    }
}
