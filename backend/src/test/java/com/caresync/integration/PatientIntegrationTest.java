package com.caresync.integration;

import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.Patient;
import com.caresync.entity.Role;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PatientIntegrationTest extends IntegrationTestBase {

    private Map<String, Object> patientBody(String name, String phone) {
        Map<String, Object> body = new HashMap<>();
        body.put("fullName", name);
        body.put("dateOfBirth", "1992-03-14");
        body.put("gender", "FEMALE");
        body.put("phone", phone);
        body.put("email", "patient@example.com");
        body.put("address", "Pune");
        body.put("bloodGroup", "B+");
        return body;
    }

    @Test
    void receptionistCanRegisterSearchViewAndUpdatePatient() throws Exception {
        String token = receptionistToken();

        String created = mockMvc.perform(json(post("/api/patients"), token, patientBody("Kavya Nair", "9000000001")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").exists())
                .andExpect(jsonPath("$.data.age").isNumber())
                .andExpect(jsonPath("$.data.registrationDate").value(LocalDate.now().toString()))
                .andReturn().getResponse().getContentAsString();
        long id = objectMapper.readTree(created).path("data").path("id").asLong();

        mockMvc.perform(withToken(get("/api/patients?search=kavya"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)));
        mockMvc.perform(withToken(get("/api/patients?search=90000000"), token))
                .andExpect(jsonPath("$.data", hasSize(1)));

        mockMvc.perform(withToken(get("/api/patients/" + id), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Kavya Nair"));

        Map<String, Object> update = patientBody("Kavya R Nair", "9000000001");
        mockMvc.perform(json(put("/api/patients/" + id), token, update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Kavya R Nair"));
    }

    @Test
    void invalidPatientReturnsFieldErrors() throws Exception {
        Map<String, Object> body = patientBody("Kavya Nair", "12345");
        body.put("email", "bad-email");
        body.put("bloodGroup", "Z+");
        body.put("dateOfBirth", LocalDate.now().plusDays(3).toString());

        mockMvc.perform(json(post("/api/patients"), receptionistToken(), body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.bloodGroup").exists())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").exists());
    }

    @Test
    void duplicatePhoneIsRejected() throws Exception {
        createPatient("Existing Person", "9000000002");
        mockMvc.perform(json(post("/api/patients"), receptionistToken(), patientBody("Another Person", "9000000002")))
                .andExpect(status().isConflict());
    }

    @Test
    void onlyAdminCanDeleteAndHistoryIsProtected() throws Exception {
        Patient free = createPatient("No History", "9000000003");
        Patient withHistory = createPatient("Has History", "9000000004");
        Doctor doctor = createDoctor("Dr. Test One", "General Medicine", "9800000001", "d1@test.local");
        createAppointment(withHistory, doctor, LocalDate.now().plusDays(1), LocalTime.of(10, 0), AppointmentStatus.SCHEDULED);

        mockMvc.perform(withToken(delete("/api/patients/" + free.getId()), receptionistToken()))
                .andExpect(status().isForbidden());

        String admin = adminToken();
        mockMvc.perform(withToken(delete("/api/patients/" + withHistory.getId()), admin))
                .andExpect(status().isConflict());
        mockMvc.perform(withToken(delete("/api/patients/" + free.getId()), admin))
                .andExpect(status().isOk());
        mockMvc.perform(withToken(get("/api/patients/" + free.getId()), admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void doctorSeesOnlyOwnPatients() throws Exception {
        Doctor doctor = createDoctor("Dr. Own Patients", "General Medicine", "9800000002", "d2@test.local");
        Patient mine = createPatient("My Patient", "9000000005");
        Patient other = createPatient("Other Patient", "9000000006");
        createAppointment(mine, doctor, LocalDate.now().plusDays(1), LocalTime.of(10, 0), AppointmentStatus.SCHEDULED);
        String token = tokenFor(createUser(Role.DOCTOR, doctor, true));

        mockMvc.perform(withToken(get("/api/patients"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].fullName").value("My Patient"));
        mockMvc.perform(withToken(get("/api/patients/" + other.getId()), token))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(post("/api/patients"), token, patientBody("Not Allowed", "9000000007")))
                .andExpect(status().isForbidden());
    }
}
