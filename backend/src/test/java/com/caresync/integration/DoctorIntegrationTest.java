package com.caresync.integration;

import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.Patient;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DoctorIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> doctorBody(String name, String specialization, String phone, String email) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", name);
        body.put("specialization", specialization);
        body.put("qualification", "MBBS, MD");
        body.put("phone", phone);
        body.put("email", email);
        body.put("consultationFee", 750);
        body.put("experienceYears", 10);
        return body;
    }

    @Test
    void adminCanCreateUpdateFilterAndDeleteDoctor() throws Exception {
        String admin = adminToken();

        String created = mockMvc.perform(json(post("/api/doctors"), admin,
                        doctorBody("Dr. Meera Joshi", "Dermatology", "9811111111", "meera@test.local")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.active").value(true))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).path("data").path("id").asLong();
        createDoctor("Dr. Other Doc", "Cardiology", "9811111112", "other@test.local");

        mockMvc.perform(withToken(get("/api/doctors?specialization=Dermatology"), admin))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].fullName").value("Dr. Meera Joshi"));
        mockMvc.perform(withToken(get("/api/doctors?search=meera"), admin))
                .andExpect(jsonPath("$.data", hasSize(1)));

        mockMvc.perform(json(put("/api/doctors/" + id), admin,
                        doctorBody("Dr. Meera Joshi", "Dermatology", "9811111111", "meera@test.local")))
                .andExpect(status().isOk());

        mockMvc.perform(json(patch("/api/doctors/" + id + "/status"), admin, Map.of("active", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));
        mockMvc.perform(withToken(get("/api/doctors?active=true&search=meera"), admin))
                .andExpect(jsonPath("$.data", hasSize(0)));

        mockMvc.perform(withToken(delete("/api/doctors/" + id), admin))
                .andExpect(status().isOk());
    }

    @Test
    void receptionistCanViewButNotManageDoctors() throws Exception {
        String token = receptionistToken();
        mockMvc.perform(withToken(get("/api/doctors"), token)).andExpect(status().isOk());
        mockMvc.perform(json(post("/api/doctors"), token,
                        doctorBody("Dr. Not Allowed", "Dermatology", "9811111113", "na@test.local")))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        createDoctor("Dr. First", "ENT", "9811111114", "same@test.local");
        mockMvc.perform(json(post("/api/doctors"), adminToken(),
                        doctorBody("Dr. Second", "ENT", "9811111115", "same@test.local")))
                .andExpect(status().isConflict());
    }

    @Test
    void doctorWithAppointmentsCannotBeDeleted() throws Exception {
        Doctor doctor = createDoctor("Dr. Busy", "ENT", "9811111116", "busy@test.local");
        Patient patient = createPatient("Some Patient", "9000000010");
        createAppointment(patient, doctor, LocalDate.now().plusDays(2), LocalTime.of(9, 0), AppointmentStatus.SCHEDULED);

        mockMvc.perform(withToken(delete("/api/doctors/" + doctor.getId()), adminToken()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Deactivate")));
    }

    @Test
    void invalidDoctorReturnsFieldErrors() throws Exception {
        Map<String, Object> body = doctorBody("Dr. Invalid", "", "123", "bad");
        body.put("consultationFee", -5);
        mockMvc.perform(json(post("/api/doctors"), adminToken(), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.specialization").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.consultationFee").exists());
    }
}
