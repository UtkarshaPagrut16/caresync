package com.caresync.service;

import com.caresync.dto.DtoMapper;
import com.caresync.dto.MedicalRecordRequest;
import com.caresync.dto.MedicalRecordResponse;
import com.caresync.dto.MedicalRecordUpdateRequest;
import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.MedicalRecord;
import com.caresync.exception.BusinessRuleException;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.security.CurrentUserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Medical records are written by the treating doctor for one appointment.
 * Access rules:
 * - ADMIN: everything.
 * - DOCTOR: create/edit records for their own appointments; read the history of patients they treat.
 * - RECEPTIONIST: no access (blocked in the controller).
 * Creating a record automatically marks the appointment COMPLETED.
 */
@Service
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final CurrentUserService currentUserService;
    private final Clock clock;

    public MedicalRecordService(MedicalRecordRepository medicalRecordRepository,
                                AppointmentRepository appointmentRepository, PatientRepository patientRepository,
                                CurrentUserService currentUserService, Clock clock) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.currentUserService = currentUserService;
        this.clock = clock;
    }

    @Transactional
    public MedicalRecordResponse create(MedicalRecordRequest request) {
        Appointment appointment = appointmentRepository.findById(request.appointmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", request.appointmentId()));

        if (currentUserService.isDoctor()
                && !appointment.getDoctor().getId().equals(currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("You can only write medical records for your own appointments.");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException("A cancelled appointment cannot have a medical record.");
        }
        if (appointment.getAppointmentDate().isAfter(LocalDate.now(clock))) {
            throw new BusinessRuleException("A medical record can only be created on or after the visit date.");
        }
        if (medicalRecordRepository.existsByAppointmentId(appointment.getId())) {
            throw new ConflictException("A medical record already exists for this appointment. "
                    + "Edit the existing record instead.");
        }

        MedicalRecord record = new MedicalRecord();
        record.setAppointment(appointment);
        record.setPatient(appointment.getPatient());
        record.setDoctor(appointment.getDoctor());
        record.setVisitDate(appointment.getAppointmentDate());
        apply(record, request.symptoms(), request.diagnosis(), request.prescription(), request.doctorNotes());

        appointment.setStatus(AppointmentStatus.COMPLETED);
        return DtoMapper.toMedicalRecordResponse(medicalRecordRepository.save(record));
    }

    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> findByPatient(Long patientId) {
        if (!patientRepository.existsById(patientId)) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        if (currentUserService.isDoctor()
                && !appointmentRepository.existsByPatientIdAndDoctorId(patientId, currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("You can only view the history of patients who have appointments with you.");
        }
        return medicalRecordRepository.findByPatientIdOrderByVisitDateDescIdDesc(patientId).stream()
                .map(DtoMapper::toMedicalRecordResponse).toList();
    }

    /** Medical Records page: admins see all records, doctors see the records they wrote. */
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> search(String query) {
        Long doctorId = currentUserService.isDoctor() ? currentUserService.requireDoctorId() : null;
        return medicalRecordRepository.search(doctorId, InputNormalizer.trimToNull(query)).stream()
                .map(DtoMapper::toMedicalRecordResponse).toList();
    }

    @Transactional(readOnly = true)
    public MedicalRecordResponse findById(Long id) {
        MedicalRecord record = getRecord(id);
        if (currentUserService.isDoctor() && !appointmentRepository.existsByPatientIdAndDoctorId(
                record.getPatient().getId(), currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("You can only view records of patients who have appointments with you.");
        }
        return DtoMapper.toMedicalRecordResponse(record);
    }

    @Transactional
    public MedicalRecordResponse update(Long id, MedicalRecordUpdateRequest request) {
        MedicalRecord record = getRecord(id);
        if (currentUserService.isDoctor()
                && !record.getDoctor().getId().equals(currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("Only the doctor who wrote this record (or an administrator) can edit it.");
        }
        apply(record, request.symptoms(), request.diagnosis(), request.prescription(), request.doctorNotes());
        return DtoMapper.toMedicalRecordResponse(record);
    }

    private void apply(MedicalRecord record, String symptoms, String diagnosis, String prescription, String notes) {
        record.setSymptoms(symptoms.trim());
        record.setDiagnosis(diagnosis.trim());
        record.setPrescription(InputNormalizer.trimToNull(prescription));
        record.setDoctorNotes(InputNormalizer.trimToNull(notes));
    }

    private MedicalRecord getRecord(Long id) {
        return medicalRecordRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medical record", id));
    }
}
