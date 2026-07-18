package com.example.patient_service.mapper;

import com.example.patient_service.domain.entity.Patient;
import com.example.patient_service.domain.enums.BloodGroup;
import com.example.patient_service.domain.enums.Gender;
import com.example.patient_service.dto.PatientDTO;
import java.time.LocalDate;
import java.util.UUID;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-07-10T23:40:14+0100",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 21.0.11 (Oracle Corporation)"
)
@Component
public class PatientMapperImpl implements PatientMapper {

    @Override
    public Patient toEntity(PatientDTO.PatientRequest request) {
        if ( request == null ) {
            return null;
        }

        Patient.PatientBuilder patient = Patient.builder();

        patient.firstName( request.firstName() );
        patient.lastName( request.lastName() );
        patient.contactNumber( request.contactNumber() );
        patient.email( request.email() );
        patient.bloodGroup( request.bloodGroup() );
        patient.dateOfBirth( request.dateOfBirth() );
        patient.gender( request.gender() );
        patient.medicalHistory( request.medicalHistory() );
        patient.address( request.address() );

        return patient.build();
    }

    @Override
    public PatientDTO.PatientResponse toResponse(Patient patient) {
        if ( patient == null ) {
            return null;
        }

        UUID id = null;
        String firstName = null;
        String lastName = null;
        String contactNumber = null;
        String email = null;
        BloodGroup bloodGroup = null;
        LocalDate dateOfBirth = null;
        Gender gender = null;
        String medicalHistory = null;
        String address = null;

        id = patient.getId();
        firstName = patient.getFirstName();
        lastName = patient.getLastName();
        contactNumber = patient.getContactNumber();
        email = patient.getEmail();
        bloodGroup = patient.getBloodGroup();
        dateOfBirth = patient.getDateOfBirth();
        gender = patient.getGender();
        medicalHistory = patient.getMedicalHistory();
        address = patient.getAddress();

        PatientDTO.PatientResponse patientResponse = new PatientDTO.PatientResponse( id, firstName, lastName, contactNumber, email, bloodGroup, dateOfBirth, gender, medicalHistory, address );

        return patientResponse;
    }

    @Override
    public void updateEntityFromRequest(PatientDTO.PatientRequest request, Patient patient) {
        if ( request == null ) {
            return;
        }

        patient.setFirstName( request.firstName() );
        patient.setLastName( request.lastName() );
        patient.setContactNumber( request.contactNumber() );
        patient.setEmail( request.email() );
        patient.setBloodGroup( request.bloodGroup() );
        patient.setDateOfBirth( request.dateOfBirth() );
        patient.setGender( request.gender() );
        patient.setMedicalHistory( request.medicalHistory() );
        patient.setAddress( request.address() );
    }
}
