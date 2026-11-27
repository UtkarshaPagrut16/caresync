package com.caresync.service;

import com.caresync.dto.DtoMapper;
import com.caresync.dto.PatientRequest;
import com.caresync.dto.PatientResponse;
import com.caresync.entity.Patient;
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
import java.util.Comparator;
import java.util.List;

/**
 * Patient business rules:
 * - phone number is unique (it identifies the patient at the front desk);
 * - date of birth cannot be in the future (age is calculated, never stored);
 * - a doctor can only see patients who have an appointment with them;
 * - a patient with appointments or medical records cannot be deleted (history is protected).
 */
@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final CurrentUserService currentUserService;
    private final Clock clock;

    public PatientService(PatientRepository patientRepository, AppointmentRepository appointmentRepository,
                          MedicalRecordRepository medicalRecordRepository, CurrentUserService currentUserService,
                          Clock clock) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.currentUserService = currentUserService;
        this.clock = clock;
    }

    @Transactional
    public PatientResponse create(PatientRequest request) {
        String phone = request.phone().trim();
        if (patientRepository.existsByPhone(phone)) {
            throw new ConflictException("A patient with phone number " + phone + " is already registered.");
        }
        Patient patient = new Patient();
        apply(patient, request);
        patient.setRegistrationDate(today());
        return toResponse(patientRepository.save(patient));
    }

    @Transactional(readOnly = true)
    public List<PatientResponse> search(String query) {
        String q = InputNormalizer.trimToNull(query);
        List<Patient> patients;
        if (currentUserService.isDoctor()) {
            patients = patientRepository.searchForDoctor(currentUserService.requireDoctorId(), q == null ? "" : q);
            patients = patients.stream().sorted(Comparator.comparing(Patient::getFullName)).toList();
        } else {
            patients = q == null ? patientRepository.findAllByOrderByFullNameAsc() : patientRepository.search(q);
        }
        return patients.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PatientResponse findById(Long id) {
        Patient patient = getPatient(id);
        checkDoctorAccess(id);
        return toResponse(patient);
    }

    @Transactional
    public PatientResponse update(Long id, PatientRequest request) {
        Patient patient = getPatient(id);
        String phone = request.phone().trim();
        if (patientRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new ConflictException("Another patient is already registered with phone number " + phone + ".");
        }
        apply(patient, request);
        return toResponse(patient);
    }

    @Transactional
    public void delete(Long id) {
        Patient patient = getPatient(id);
        if (medicalRecordRepository.existsByPatientId(id)) {
            throw new ConflictException(patient.getFullName() + " has medical records and cannot be deleted. "
                    + "Medical history must be preserved.");
        }
        if (appointmentRepository.existsByPatientId(id)) {
            throw new ConflictException(patient.getFullName() + " has appointments and cannot be deleted. "
                    + "Delete or cancel the appointments first.");
        }
        patientRepository.delete(patient);
    }

    /** Throws 403 when a doctor tries to open a patient they have never had an appointment with. */
    void checkDoctorAccess(Long patientId) {
        if (currentUserService.isDoctor()
                && !appointmentRepository.existsByPatientIdAndDoctorId(patientId, currentUserService.requireDoctorId())) {
            throw new AccessDeniedException("You can only view patients who have appointments with you.");
        }
    }

    Patient getPatient(Long id) {
        return patientRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }

    private void apply(Patient patient, PatientRequest request) {
        if (request.dateOfBirth().isAfter(today())) {
            throw new BusinessRuleException("Date of birth cannot be in the future.");
        }
        if (request.dateOfBirth().isBefore(today().minusYears(130))) {
            throw new BusinessRuleException("Date of birth is not realistic (more than 130 years ago).");
        }
        patient.setFullName(InputNormalizer.cleanName(request.fullName()));
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setPhone(request.phone().trim());
        patient.setEmail(InputNormalizer.normalizeEmail(request.email()));
        patient.setAddress(InputNormalizer.trimToNull(request.address()));
        patient.setBloodGroup(InputNormalizer.trimToNull(request.bloodGroup()));
    }

    private PatientResponse toResponse(Patient patient) {
        return DtoMapper.toPatientResponse(patient, today());
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
