package com.example.patient_service.mapper;

import com.example.patient_service.dto.PatientDTO.PatientRequest;
import com.example.patient_service.dto.PatientDTO.PatientResponse;
import com.example.patient_service.domain.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PatientMapper {
    Patient toEntity(PatientRequest request);

    PatientResponse toResponse(Patient patient);

    void updateEntityFromRequest(PatientRequest request, @MappingTarget Patient patient);
}
