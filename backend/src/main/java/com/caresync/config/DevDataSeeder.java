package com.caresync.config;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.DoctorAvailability;
import com.caresync.entity.Gender;
import com.caresync.entity.MedicalRecord;
import com.caresync.entity.Patient;
import com.caresync.entity.Role;
import com.caresync.entity.User;
import com.caresync.repository.AppointmentRepository;
import com.caresync.repository.DoctorAvailabilityRepository;
import com.caresync.repository.DoctorRepository;
import com.caresync.repository.MedicalRecordRepository;
import com.caresync.repository.PatientRepository;
import com.caresync.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * DEVELOPMENT ONLY demo data. Runs only when SEED_DEMO_DATA=true AND the users table is empty,
 * so it never overwrites real data and runs at most once. Dates are relative to the day of the
 * first start, so the dashboard always shows past, today's and upcoming appointments.
 * Every demo account uses the password from DEMO_PASSWORD (default documented in README).
 */
@Component
@Order(1)
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public DevDataSeeder(AppProperties appProperties, UserRepository userRepository, DoctorRepository doctorRepository,
                         DoctorAvailabilityRepository availabilityRepository, PatientRepository patientRepository,
                         AppointmentRepository appointmentRepository, MedicalRecordRepository medicalRecordRepository,
                         PasswordEncoder passwordEncoder, Clock clock) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.count() > 0) {
            log.info("Demo seed skipped: the database already contains users.");
            return;
        }
        String password = appProperties.seed().demoPassword();
        if (password == null || password.length() < 8) {
            log.warn("Demo seed skipped: DEMO_PASSWORD must be at least 8 characters.");
            return;
        }
        LocalDate today = LocalDate.now(clock);
        Set<DayOfWeek> everyDay = EnumSet.allOf(DayOfWeek.class);
        Set<DayOfWeek> monToSat = EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
        Set<DayOfWeek> monWedFri = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);

        // ---- Doctors + weekly availability ----
        Doctor mehta = doctor("Dr. Arjun Mehta", "General Medicine", "MBBS, MD (General Medicine)",
                "9876543210", "arjun.mehta@caresync.local", "500.00", 12);
        Doctor sharma = doctor("Dr. Priya Sharma", "Cardiology", "MBBS, MD, DM (Cardiology)",
                "9876543211", "priya.sharma@caresync.local", "1200.00", 15);
        Doctor verma = doctor("Dr. Rahul Verma", "Pediatrics", "MBBS, MD (Pediatrics)",
                "9876543212", "rahul.verma@caresync.local", "800.00", 8);

        schedule(mehta, everyDay, LocalTime.of(9, 0), LocalTime.of(17, 0), 30);
        schedule(sharma, monToSat, LocalTime.of(10, 0), LocalTime.of(16, 0), 20);
        schedule(verma, monWedFri, LocalTime.of(9, 0), LocalTime.of(13, 0), 30);

        // ---- Patients ----
        Patient ravi = patient("Ravi Kumar", LocalDate.of(1988, 4, 12), Gender.MALE, "9123456780",
                "ravi.kumar@example.com", "12 MG Road, Bengaluru", "B+", today.minusDays(40));
        Patient ananya = patient("Ananya Iyer", LocalDate.of(1995, 9, 23), Gender.FEMALE, "9123456781",
                "ananya.iyer@example.com", "45 Anna Nagar, Chennai", "O+", today.minusDays(30));
        Patient faisal = patient("Mohammed Faisal", LocalDate.of(1972, 1, 5), Gender.MALE, "9123456782",
                null, "8 Banjara Hills, Hyderabad", "A-", today.minusDays(21));
        Patient sneha = patient("Sneha Patel", LocalDate.of(2016, 6, 30), Gender.FEMALE, "9123456783",
                "patel.family@example.com", "22 CG Road, Ahmedabad", "AB+", today.minusDays(14));
        Patient vikram = patient("Vikram Singh", LocalDate.of(1960, 11, 18), Gender.MALE, "9123456784",
                "vikram.singh@example.com", "5 Civil Lines, Jaipur", "O-", today.minusDays(10));

        // ---- Past visits with medical records ----
        Appointment a1 = appointment(ravi, mehta, today.minusDays(7), LocalTime.of(10, 0), 30,
                AppointmentStatus.COMPLETED, "Fever and body ache");
        record(a1, "Fever (101 F) for 3 days, body ache, mild sore throat.", "Viral fever",
                "Paracetamol 650 mg three times daily after food for 3 days. Plenty of oral fluids.",
                "Review if fever persists beyond 3 days.");

        Appointment a2 = appointment(ananya, mehta, today.minusDays(5), LocalTime.of(11, 0), 30,
                AppointmentStatus.COMPLETED, "Recurring headache");
        record(a2, "Frontal headache for 2 weeks, worse in the evening, long screen time.", "Tension-type headache",
                "Ibuprofen 400 mg when required (max 2 per day). Screen breaks every hour.",
                "Advised eye examination if symptoms continue.");

        LocalDate sharmaPast = nearestWorkingDay(monToSat, today.minusDays(3), -1);
        Appointment a3 = appointment(vikram, sharma, sharmaPast, LocalTime.of(10, 0), 20,
                AppointmentStatus.COMPLETED, "Blood pressure follow-up");
        record(a3, "Occasional dizziness, BP 150/95 mmHg.", "Stage 1 hypertension",
                "Amlodipine 5 mg once daily. Low-salt diet, 30 minutes walk daily.",
                "Home BP log for 2 weeks; follow-up visit.");

        appointment(faisal, mehta, today.minusDays(2), LocalTime.of(14, 0), 30,
                AppointmentStatus.CANCELLED, "Routine check-up");

        // ---- Today ----
        appointment(faisal, mehta, today, LocalTime.of(9, 30), 30, AppointmentStatus.CONFIRMED, "Diabetes review");
        appointment(sneha, mehta, today, LocalTime.of(11, 0), 30, AppointmentStatus.CONFIRMED, "Cough and cold");
        appointment(vikram, mehta, today, LocalTime.of(15, 0), 30, AppointmentStatus.SCHEDULED, "General check-up");
        appointment(ananya, mehta, today, LocalTime.of(16, 0), 30, AppointmentStatus.SCHEDULED, "Follow-up visit");

        // ---- Upcoming ----
        appointment(ravi, sharma, nearestWorkingDay(monToSat, today.plusDays(1), 1), LocalTime.of(10, 20), 20,
                AppointmentStatus.SCHEDULED, "Chest discomfort evaluation");
        appointment(sneha, verma, nearestWorkingDay(monWedFri, today.plusDays(1), 1), LocalTime.of(9, 30), 30,
                AppointmentStatus.CONFIRMED, "Vaccination and growth check");
        appointment(ravi, mehta, today.plusDays(2), LocalTime.of(12, 0), 30,
                AppointmentStatus.SCHEDULED, "Fever follow-up");
        appointment(vikram, mehta, today.plusDays(3), LocalTime.of(10, 0), 30,
                AppointmentStatus.CANCELLED, "Patient travelling");

        // ---- Login accounts ----
        user("Clinic Administrator", "admin@caresync.local", password, Role.ADMIN, null, true);
        user("Neha Kapoor", "reception@caresync.local", password, Role.RECEPTIONIST, null, true);
        user("Dr. Arjun Mehta", "arjun.mehta@caresync.local", password, Role.DOCTOR, mehta, true);
        user("Dr. Priya Sharma", "priya.sharma@caresync.local", password, Role.DOCTOR, sharma, true);
        user("Sunil Rao", "sunil.rao@caresync.local", password, Role.RECEPTIONIST, null, false); // pending approval

        log.info("Demo data loaded: 3 doctors, 5 patients, 12 appointments, 3 medical records, 5 users.");
        log.info("Demo logins: admin@caresync.local, reception@caresync.local, arjun.mehta@caresync.local "
                + "(password = DEMO_PASSWORD from env.properties)");
    }

    private Doctor doctor(String name, String specialization, String qualification, String phone, String email,
                          String fee, int experience) {
        Doctor d = new Doctor();
        d.setFullName(name);
        d.setSpecialization(specialization);
        d.setQualification(qualification);
        d.setPhone(phone);
        d.setEmail(email);
        d.setConsultationFee(new BigDecimal(fee));
        d.setExperienceYears(experience);
        d.setActive(true);
        return doctorRepository.save(d);
    }

    private void schedule(Doctor doctor, Set<DayOfWeek> days, LocalTime start, LocalTime end, int slot) {
        for (DayOfWeek day : days) {
            DoctorAvailability a = new DoctorAvailability();
            a.setDoctor(doctor);
            a.setDayOfWeek(day);
            a.setStartTime(start);
            a.setEndTime(end);
            a.setSlotDurationMinutes(slot);
            a.setActive(true);
            doctor.getAvailabilities().add(a);
            availabilityRepository.save(a);
        }
    }

    private Patient patient(String name, LocalDate dob, Gender gender, String phone, String email, String address,
                            String bloodGroup, LocalDate registered) {
        Patient p = new Patient();
        p.setFullName(name);
        p.setDateOfBirth(dob);
        p.setGender(gender);
        p.setPhone(phone);
        p.setEmail(email);
        p.setAddress(address);
        p.setBloodGroup(bloodGroup);
        p.setRegistrationDate(registered);
        return patientRepository.save(p);
    }

    private Appointment appointment(Patient patient, Doctor doctor, LocalDate date, LocalTime start, int minutes,
                                    AppointmentStatus status, String reason) {
        Appointment a = new Appointment();
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setAppointmentDate(date);
        a.setStartTime(start);
        a.setEndTime(start.plusMinutes(minutes));
        a.setStatus(status);
        a.setReason(reason);
        return appointmentRepository.save(a);
    }

    private void record(Appointment appointment, String symptoms, String diagnosis, String prescription, String notes) {
        MedicalRecord r = new MedicalRecord();
        r.setAppointment(appointment);
        r.setPatient(appointment.getPatient());
        r.setDoctor(appointment.getDoctor());
        r.setVisitDate(appointment.getAppointmentDate());
        r.setSymptoms(symptoms);
        r.setDiagnosis(diagnosis);
        r.setPrescription(prescription);
        r.setDoctorNotes(notes);
        medicalRecordRepository.save(r);
    }

    private void user(String name, String email, String password, Role role, Doctor doctor, boolean active) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(password));
        u.setRole(role);
        u.setDoctor(doctor);
        u.setActive(active);
        userRepository.save(u);
    }

    /** Walks from the start date (step -1 = backwards, +1 = forwards) to the first day the doctor works. */
    private LocalDate nearestWorkingDay(Set<DayOfWeek> days, LocalDate start, int step) {
        LocalDate date = start;
        while (!days.contains(date.getDayOfWeek())) {
            date = date.plusDays(step);
        }
        return date;
    }
}
