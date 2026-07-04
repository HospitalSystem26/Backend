package com.hospital.appointment_service.repository;

import com.hospital.appointment_service.domain.entity.Appointment;
import com.hospital.appointment_service.domain.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    boolean existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusNot(
            UUID doctorId, LocalDate date, LocalTime startTime, AppointmentStatus status);

    Page<Appointment> findByPatientId(UUID patientId, Pageable pageable);
    Page<Appointment> findByPatientIdAndStatus(UUID patientId, AppointmentStatus status, Pageable pageable);

    Page<Appointment> findByDoctorId(UUID doctorId, Pageable pageable);
    Page<Appointment> findByDoctorIdAndStatus(UUID doctorId, AppointmentStatus status, Pageable pageable);
    List<Appointment> findByDoctorIdAndAppointmentDate(UUID doctorId, LocalDate date);

    Page<Appointment> findByStatus(AppointmentStatus status, Pageable pageable);

    // FIXED: Compare date and time separately instead of using CONCAT
    @Query("SELECT a FROM Appointment a WHERE a.status = 'CONFIRMED' " +
            "AND a.reminder24hSent = false " +
            "AND a.appointmentDate = :date " +
            "AND a.startTime BETWEEN :fromTime AND :toTime")
    List<Appointment> findAppointmentsNeedingReminder24h(
            @Param("date") LocalDate date,
            @Param("fromTime") LocalTime fromTime,
            @Param("toTime") LocalTime toTime);

    @Query("SELECT a FROM Appointment a WHERE a.status = 'CONFIRMED' " +
            "AND a.reminder1hSent = false " +
            "AND a.appointmentDate = :date " +
            "AND a.startTime BETWEEN :fromTime AND :toTime")
    List<Appointment> findAppointmentsNeedingReminder1h(
            @Param("date") LocalDate date,
            @Param("fromTime") LocalTime fromTime,
            @Param("toTime") LocalTime toTime);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.doctorId = :doctorId AND a.status = :status")
    long countByDoctorIdAndStatus(@Param("doctorId") UUID doctorId, @Param("status") AppointmentStatus status);

    List<Appointment> findByPatientIdAndStatus(UUID patientId, AppointmentStatus status);

    @Query("SELECT a.startTime FROM Appointment a WHERE a.doctorId = :doctorId " +
            "AND a.appointmentDate = :date AND a.status != 'CANCELLED'")
    List<LocalTime> findBookedSlotsByDoctorAndDate(@Param("doctorId") UUID doctorId,
                                                   @Param("date") LocalDate date);
}