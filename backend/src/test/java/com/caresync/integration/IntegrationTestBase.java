package com.caresync.integration;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.entity.Gender;
import com.caresync.entity.Patient;
import com.caresync.entity.Role;
import com.caresync.entity.User;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.repository.UserRepository;
import com.caresync.security.JwtService;
import com.caresync.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Starts the full application (all layers, real security, H2 database) for each test class.
 * @Transactional rolls back every test, so tests never affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
abstract class IntegrationTestBase {

    protected static final String PASSWORD = "Secret@123";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected ObjectMapper objectMapper;
    @Autowired protected UserRepository userRepository;
    @Autowired protected DoctorRepository doctorRepository;
    @Autowired protected DoctorAvailabilityRepository availabilityRepository;
    @Autowired protected PatientRepository patientRepository;
    @Autowired protected AppointmentRepository appointmentRepository;
    @Autowired protected MedicalRecordRepository medicalRecordRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected JwtService jwtService;

    private int counter = 0;

    protected User createUser(Role role, Doctor doctor, boolean active) {
        counter++;
        User user = new User();
        user.setFullName("Test " + role.name().charAt(0) + role.name().substring(1).toLowerCase());
        user.setEmail(role.name().toLowerCase() + counter + "@test.local");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole(role);
        user.setDoctor(doctor);
        user.setActive(active);
        return userRepository.save(user);
    }

    protected String tokenFor(User user) {
        return jwtService.generateToken(UserPrincipal.from(user));
    }

    protected String adminToken() {
        return tokenFor(createUser(Role.ADMIN, null, true));
    }

    protected String receptionistToken() {
        return tokenFor(createUser(Role.RECEPTIONIST, null, true));
    }

    protected Doctor createDoctor(String name, String specialization, String phone, String email) {
        Doctor doctor = new Doctor();
        doctor.setFullName(name);
        doctor.setSpecialization(specialization);
        doctor.setQualification("MBBS");
        doctor.setPhone(phone);
        doctor.setEmail(email);
        doctor.setConsultationFee(new BigDecimal("500.00"));
        doctor.setExperienceYears(5);
        doctor.setActive(true);
        return doctorRepository.save(doctor);
    }

    /** Doctor works every day of the week 09:00-17:00 with 30-minute slots. */
    protected void worksEveryDay(Doctor doctor) {
        for (DayOfWeek day : DayOfWeek.values()) {
            DoctorAvailability a = new DoctorAvailability();
            a.setDoctor(doctor);
            a.setDayOfWeek(day);
            a.setStartTime(LocalTime.of(9, 0));
            a.setEndTime(LocalTime.of(17, 0));
            a.setSlotDurationMinutes(30);
            a.setActive(true);
            doctor.getAvailabilities().add(a);
            availabilityRepository.save(a);
        }
    }

    protected Patient createPatient(String name, String phone) {
        Patient patient = new Patient();
        patient.setFullName(name);
        patient.setDateOfBirth(LocalDate.of(1990, 5, 15));
        patient.setGender(Gender.FEMALE);
        patient.setPhone(phone);
        patient.setRegistrationDate(LocalDate.now());
        return patientRepository.save(patient);
    }

    protected Appointment createAppointment(Patient patient, Doctor doctor, LocalDate date, LocalTime start,
                                            AppointmentStatus status) {
        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setAppointmentDate(date);
        a.setStartTime(start);
        a.setEndTime(start.plusMinutes(30));
        a.setStatus(status);
        return appointmentRepository.save(a);
    }

    protected MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder builder, String token) {
        return builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    protected MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, String token, Object body)
            throws Exception {
        return withToken(builder, token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }
}
