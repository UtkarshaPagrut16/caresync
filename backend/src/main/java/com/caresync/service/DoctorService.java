package com.caresync.service;

import com.caresync.dto.DoctorRequest;
import com.caresync.dto.DoctorResponse;
import com.caresync.dto.DtoMapper;
import com.caresync.entity.Doctor;
import com.caresync.exception.ConflictException;
import com.caresync.exception.ResourceNotFoundException;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Doctor business rules:
 * - email and phone are unique;
 * - a doctor with appointments, medical records or a login account cannot be deleted;
 *   deactivate them instead (history stays, no new bookings are accepted).
 */
@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;

    public DoctorService(DoctorRepository doctorRepository, AppointmentRepository appointmentRepository,
                         MedicalRecordRepository medicalRecordRepository, UserRepository userRepository) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public DoctorResponse create(DoctorRequest request) {
        String email = InputNormalizer.normalizeEmail(request.email());
        String phone = request.phone().trim();
        if (doctorRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A doctor with email " + email + " already exists.");
        }
        if (doctorRepository.existsByPhone(phone)) {
            throw new ConflictException("A doctor with phone number " + phone + " already exists.");
        }
        Doctor doctor = new Doctor();
        apply(doctor, request);
        doctor.setActive(request.active() == null || request.active());
        return toResponse(doctorRepository.save(doctor));
    }

    @Transactional(readOnly = true)
    public List<DoctorResponse> search(String query, String specialization, Boolean active) {
        return doctorRepository.search(InputNormalizer.trimToNull(query),
                        InputNormalizer.trimToNull(specialization), active)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DoctorResponse findById(Long id) {
        return toResponse(getDoctor(id));
    }

    @Transactional(readOnly = true)
    public List<String> specializations() {
        return doctorRepository.findAllSpecializations();
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorRequest request) {
        Doctor doctor = getDoctor(id);
        String email = InputNormalizer.normalizeEmail(request.email());
        String phone = request.phone().trim();
        if (doctorRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Another doctor already uses email " + email + ".");
        }
        if (doctorRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new ConflictException("Another doctor already uses phone number " + phone + ".");
        }
        apply(doctor, request);
        if (request.active() != null) {
            doctor.setActive(request.active());
        }
        return toResponse(doctor);
    }

    @Transactional
    public DoctorResponse setActive(Long id, boolean active) {
        Doctor doctor = getDoctor(id);
        doctor.setActive(active);
        return toResponse(doctor);
    }

    @Transactional
    public void delete(Long id) {
        Doctor doctor = getDoctor(id);
        if (appointmentRepository.existsByDoctorId(id) || medicalRecordRepository.existsByDoctorId(id)) {
            throw new ConflictException(doctor.getFullName() + " has appointment or medical-record history "
                    + "and cannot be deleted. Deactivate the doctor instead.");
        }
        if (userRepository.existsByDoctorId(id)) {
            throw new ConflictException(doctor.getFullName() + " is linked to a user account. "
                    + "Delete or re-link that account in User Management first, or deactivate the doctor.");
        }
        doctorRepository.delete(doctor); // availability rows are removed by cascade
    }

    Doctor getDoctor(Long id) {
        return doctorRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }

    private void apply(Doctor doctor, DoctorRequest request) {
        doctor.setFullName(InputNormalizer.cleanName(request.fullName()));
        doctor.setSpecialization(InputNormalizer.cleanName(request.specialization()));
        doctor.setQualification(InputNormalizer.cleanName(request.qualification()));
        doctor.setPhone(request.phone().trim());
        doctor.setEmail(InputNormalizer.normalizeEmail(request.email()));
        doctor.setConsultationFee(request.consultationFee());
        doctor.setExperienceYears(request.experienceYears());
    }

    private DoctorResponse toResponse(Doctor doctor) {
        return DtoMapper.toDoctorResponse(doctor, userRepository.existsByDoctorId(doctor.getId()));
    }
}
