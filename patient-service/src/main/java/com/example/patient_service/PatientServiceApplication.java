package com.example.patient_service;

import com.example.patient_service.domain.entity.Patient;
import com.example.patient_service.domain.enums.BloodGroup;
import com.example.patient_service.domain.enums.Gender;
import com.example.patient_service.repository.PatientRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.List;

@SpringBootApplication
public class PatientServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(PatientServiceApplication.class, args);
	}

	@Bean
	public CommandLineRunner seedPatients(PatientRepository repository) {
		return args -> {
			List<Patient> seedList = List.of(
					Patient.builder()
							.firstName("Favour")
							.lastName("Anyia")
							.email("anyiafavour15@gmail.com")
							.contactNumber("+2348123456789")
							.bloodGroup(BloodGroup.A_POSITIVE)
							.gender(Gender.FEMALE)
							.dateOfBirth(LocalDate.of(2000, 4, 12))
							.medicalHistory("Registered Patient")
							.address("Lagos, Nigeria")
							.build(),
					Patient.builder()
							.firstName("Daniel")
							.lastName("Mojekwu")
							.email("chibuzodany4@gmail.com")
							.contactNumber("09041771909")
							.bloodGroup(BloodGroup.A_POSITIVE)
							.gender(Gender.MALE)
							.dateOfBirth(LocalDate.of(1996, 6, 29))
							.medicalHistory("Hypertension history")
							.address("Lagos, Nigeria")
							.build(),
					Patient.builder()
							.firstName("Joel")
							.lastName("Nomin")
							.email("nominjoel111@gmail.com")
							.contactNumber("+2348012345678")
							.bloodGroup(BloodGroup.O_POSITIVE)
							.gender(Gender.MALE)
							.dateOfBirth(LocalDate.of(1994, 3, 15))
							.medicalHistory("Mild Asthma")
							.address("Abuja, Nigeria")
							.build(),
					Patient.builder()
							.firstName("Sarah")
							.lastName("Jenkins")
							.email("sarah.j@example.com")
							.contactNumber("+14155550192")
							.bloodGroup(BloodGroup.B_POSITIVE)
							.gender(Gender.FEMALE)
							.dateOfBirth(LocalDate.of(1990, 8, 22))
							.medicalHistory("Type 2 Diabetes")
							.address("New York, USA")
							.build(),
					Patient.builder()
							.firstName("Amina")
							.lastName("Yusuf")
							.email("amina.yusuf@example.com")
							.contactNumber("+2348099887766")
							.bloodGroup(BloodGroup.O_NEGATIVE)
							.gender(Gender.FEMALE)
							.dateOfBirth(LocalDate.of(1998, 11, 4))
							.medicalHistory("No known allergies")
							.address("Kano, Nigeria")
							.build(),
					Patient.builder()
							.firstName("Michael")
							.lastName("Chang")
							.email("m.chang@example.com")
							.contactNumber("+14085550143")
							.bloodGroup(BloodGroup.AB_POSITIVE)
							.gender(Gender.MALE)
							.dateOfBirth(LocalDate.of(1987, 1, 30))
							.medicalHistory("Post-op ACL rehab")
							.address("California, USA")
							.build(),
					Patient.builder()
							.firstName("Grace")
							.lastName("Ebuka")
							.email("grace.ebuka@example.com")
							.contactNumber("+2348033445566")
							.bloodGroup(BloodGroup.A_NEGATIVE)
							.gender(Gender.FEMALE)
							.dateOfBirth(LocalDate.of(2001, 7, 19))
							.medicalHistory("Mild Iron-deficiency anemia")
							.address("Port Harcourt, Nigeria")
							.build()
			);

			for (Patient p : seedList) {
				try {
					if (repository.findByContactNumber(p.getContactNumber()).isEmpty()) {
						repository.save(p);
					}
				} catch (Exception e) {
					// Ignore duplicates
				}
			}
		};
	}
}
