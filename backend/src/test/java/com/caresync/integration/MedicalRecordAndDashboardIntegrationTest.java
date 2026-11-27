package com.caresync.integration;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.Patient;
import com.caresync.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MedicalRecordAndDashboardIntegrationTest extends IntegrationTestBase {

    private Doctor doctor;
    private Doctor otherDoctor;
    private Patient patient;
    private String doctorToken;
    private String otherDoctorToken;
    private Appointment todayVisit;

    @BeforeEach
    void setUp() {
        doctor = createDoctor("Dr. Record Writer", "General Medicine", "9833333331", "writer@test.local");
        otherDoctor = createDoctor("Dr. Someone Else", "ENT", "9833333332", "else@test.local");
        patient = createPatient("Record Patient", "9000000201");
        todayVisit = createAppointment(patient, doctor, LocalDate.now(), LocalTime.of(9, 0), AppointmentStatus.CONFIRMED);
        doctorToken = tokenFor(createUser(Role.DOCTOR, doctor, true));
        otherDoctorToken = tokenFor(createUser(Role.DOCTOR, otherDoctor, true));
    }

    private Map<String, Object> recordBody(Long appointmentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("appointmentId", appointmentId);
        body.put("symptoms", "Cough for 5 days");
        body.put("diagnosis", "Upper respiratory tract infection");
        body.put("prescription", "Steam inhalation, warm fluids");
        body.put("doctorNotes", "Review after one week");
        return body;
    }

    @Test
    void doctorCreatesRecordAndAppointmentBecomesCompleted() throws Exception {
        mockMvc.perform(withToken(get("/api/appointments?recordPending=true"), doctorToken))
                .andExpect(jsonPath("$.data", hasSize(1)));

        String created = mockMvc.perform(json(post("/api/medical-records"), doctorToken, recordBody(todayVisit.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.patientName").value("Record Patient"))
                .andExpect(jsonPath("$.data.doctorName").value("Dr. Record Writer"))
                .andExpect(jsonPath("$.data.visitDate").value(LocalDate.now().toString()))
                .andReturn().getResponse().getContentAsString();
        long recordId = objectMapper.readTree(created).path("data").path("id").asLong();

        assertThat(appointmentRepository.findById(todayVisit.getId()).orElseThrow().getStatus())
                .isEqualTo(AppointmentStatus.COMPLETED);

        mockMvc.perform(withToken(get("/api/appointments?recordPending=true"), doctorToken))
                .andExpect(jsonPath("$.data", hasSize(0)));

        // second record for the same appointment is refused
        mockMvc.perform(json(post("/api/medical-records"), doctorToken, recordBody(todayVisit.getId())))
                .andExpect(status().isConflict());

        mockMvc.perform(withToken(get("/api/medical-records/patient/" + patient.getId()), doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));

        Map<String, Object> update = recordBody(todayVisit.getId());
        update.put("diagnosis", "Acute bronchitis");
        mockMvc.perform(json(put("/api/medical-records/" + recordId), doctorToken, update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.diagnosis").value("Acute bronchitis"));

        // another doctor can neither edit nor read this patient's history
        mockMvc.perform(json(put("/api/medical-records/" + recordId), otherDoctorToken, update))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(get("/api/medical-records/patient/" + patient.getId()), otherDoctorToken))
                .andExpect(status().isForbidden());

        // admin can read everything
        mockMvc.perform(withToken(get("/api/medical-records"), adminToken()))
                .andExpect(jsonPath("$.data", hasSize(1)));
    }

    @Test
    void receptionistHasNoAccessToMedicalRecords() throws Exception {
        String receptionist = receptionistToken();
        mockMvc.perform(withToken(get("/api/medical-records/patient/" + patient.getId()), receptionist))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(post("/api/medical-records"), receptionist, recordBody(todayVisit.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void recordValidationAndRules() throws Exception {
        Map<String, Object> missing = recordBody(todayVisit.getId());
        missing.put("diagnosis", "");
        mockMvc.perform(json(post("/api/medical-records"), doctorToken, missing))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.diagnosis").exists());

        Appointment future = createAppointment(patient, doctor, LocalDate.now().plusDays(3), LocalTime.of(9, 0),
                AppointmentStatus.SCHEDULED);
        mockMvc.perform(json(post("/api/medical-records"), doctorToken, recordBody(future.getId())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(json(post("/api/medical-records"), otherDoctorToken, recordBody(todayVisit.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void dashboardCountsComeFromDatabase() throws Exception {
        createAppointment(patient, doctor, LocalDate.now().plusDays(2), LocalTime.of(10, 0), AppointmentStatus.SCHEDULED);
        createAppointment(patient, otherDoctor, LocalDate.now().plusDays(2), LocalTime.of(11, 0), AppointmentStatus.CANCELLED);

        mockMvc.perform(withToken(get("/api/dashboard/stats"), adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.scope").value("CLINIC"))
                .andExpect(jsonPath("$.data.totalPatients").value(1))
                .andExpect(jsonPath("$.data.totalDoctors").value(2))
                .andExpect(jsonPath("$.data.todayAppointments").value(1))
                .andExpect(jsonPath("$.data.upcomingAppointments").value(1))
                .andExpect(jsonPath("$.data.cancelledAppointments").value(1))
                .andExpect(jsonPath("$.data.nextSevenDays", hasSize(7)))
                .andExpect(jsonPath("$.data.doctorAvailability", hasSize(2)));

        mockMvc.perform(withToken(get("/api/dashboard/stats"), otherDoctorToken))
                .andExpect(jsonPath("$.data.scope").value("DOCTOR"))
                .andExpect(jsonPath("$.data.todayAppointments").value(0))
                .andExpect(jsonPath("$.data.cancelledAppointments").value(1));

        mockMvc.perform(withToken(get("/api/dashboard/appointments"), adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)));
    }
}
