package com.caresync.integration;

import com.caresync.entity.Appointment;
import com.caresync.entity.AppointmentStatus;
import com.caresync.entity.Doctor;
import com.caresync.entity.Patient;
import com.caresync.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end booking tests through the real API and the real conflict queries. */
class AppointmentIntegrationTest extends IntegrationTestBase {

    private Doctor doctor;
    private Patient patient;
    private Patient otherPatient;
    private String receptionist;
    private final LocalDate futureDate = LocalDate.now().plusDays(7);

    @BeforeEach
    void setUp() {
        doctor = createDoctor("Dr. Booking Test", "General Medicine", "9822222221", "booking@test.local");
        worksEveryDay(doctor);
        patient = createPatient("Booking Patient", "9000000101");
        otherPatient = createPatient("Second Patient", "9000000102");
        receptionist = receptionistToken();
    }

    private Map<String, Object> booking(Patient p, LocalDate date, String time) {
        Map<String, Object> body = new HashMap<>();
        body.put("patientId", p.getId());
        body.put("doctorId", doctor.getId());
        body.put("appointmentDate", date.toString());
        body.put("startTime", time);
        body.put("reason", "Consultation");
        return body;
    }

    private long book(Patient p, String time) throws Exception {
        String response = mockMvc.perform(json(post("/api/appointments"), receptionist, booking(p, futureDate, time)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void bookingSucceedsAndEndTimeComesFromAvailability() throws Exception {
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, futureDate, "10:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.startTime").value("10:00"))
                .andExpect(jsonPath("$.data.endTime").value("10:30"))
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"));
    }

    @Test
    void overlappingBookingForSameDoctorIsRejected() throws Exception {
        book(patient, "10:00");
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(otherPatient, futureDate, "10:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("already has an appointment from 10:00 to 10:30")));
    }

    @Test
    void samePatientCannotBeBookedTwiceAtSameTime() throws Exception {
        book(patient, "10:00");
        Doctor second = createDoctor("Dr. Second Doctor", "ENT", "9822222222", "second@test.local");
        worksEveryDay(second);
        Map<String, Object> body = booking(patient, futureDate, "10:00");
        body.put("doctorId", second.getId());

        mockMvc.perform(json(post("/api/appointments"), receptionist, body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("Booking Patient already has an appointment")));
    }

    @Test
    void cancelledAppointmentFreesTheSlot() throws Exception {
        long id = book(patient, "11:00");
        mockMvc.perform(json(patch("/api/appointments/" + id + "/status"), receptionist, Map.of("status", "CANCELLED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(otherPatient, futureDate, "11:00")))
                .andExpect(status().isCreated());
    }

    @Test
    void pastDateIsRejected() throws Exception {
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, LocalDate.now().minusDays(1), "10:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("past")));
    }

    @Test
    void outsideWorkingHoursAndInvalidSlotAreRejected() throws Exception {
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, futureDate, "18:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("outside working hours")));
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, futureDate, "10:10")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("not a valid slot start")));
    }

    @Test
    void nonWorkingDayIsRejected() throws Exception {
        DayOfWeek day = futureDate.getDayOfWeek();
        availabilityRepository.findByDoctorIdAndDayOfWeek(doctor.getId(), day).ifPresent(a -> {
            a.setActive(false);
            availabilityRepository.saveAndFlush(a);
        });
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, futureDate, "10:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("does not work on")));
    }

    @Test
    void inactiveDoctorAndUnknownPatientAreRejected() throws Exception {
        Map<String, Object> unknown = booking(patient, futureDate, "10:00");
        unknown.put("patientId", 999999);
        mockMvc.perform(json(post("/api/appointments"), receptionist, unknown))
                .andExpect(status().isNotFound());

        doctor.setActive(false);
        doctorRepository.saveAndFlush(doctor);
        mockMvc.perform(json(post("/api/appointments"), receptionist, booking(patient, futureDate, "10:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("inactive")));
    }

    @Test
    void rescheduleMovesAppointmentAndChecksConflicts() throws Exception {
        long first = book(patient, "09:00");
        book(otherPatient, "09:30");

        mockMvc.perform(json(put("/api/appointments/" + first), receptionist, booking(patient, futureDate, "09:30")))
                .andExpect(status().isConflict());

        mockMvc.perform(json(put("/api/appointments/" + first), receptionist, booking(patient, futureDate, "14:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.startTime").value("14:00"));

        // moving within its own slot (same time) is allowed because it ignores itself
        mockMvc.perform(json(put("/api/appointments/" + first), receptionist, booking(patient, futureDate, "14:00")))
                .andExpect(status().isOk());
    }

    @Test
    void slotsEndpointReflectsBookings() throws Exception {
        book(patient, "09:00");
        mockMvc.perform(withToken(get("/api/availability/doctor/" + doctor.getId() + "/slots?date=" + futureDate), receptionist))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.working").value(true))
                .andExpect(jsonPath("$.data.slots", hasSize(16)))
                .andExpect(jsonPath("$.data.slots[0].status").value("BOOKED"))
                .andExpect(jsonPath("$.data.slots[1].status").value("AVAILABLE"));
    }

    @Test
    void filtersAndDoctorScoping() throws Exception {
        book(patient, "09:00");
        Doctor other = createDoctor("Dr. Other Scope", "ENT", "9822222223", "scope@test.local");
        createAppointment(otherPatient, other, futureDate, LocalTime.of(9, 0), AppointmentStatus.SCHEDULED);

        mockMvc.perform(withToken(get("/api/appointments?date=" + futureDate), receptionist))
                .andExpect(jsonPath("$.data", hasSize(2)));
        mockMvc.perform(withToken(get("/api/appointments?doctorId=" + doctor.getId()), receptionist))
                .andExpect(jsonPath("$.data", hasSize(1)));
        mockMvc.perform(withToken(get("/api/appointments?search=second"), receptionist))
                .andExpect(jsonPath("$.data", hasSize(1)));
        mockMvc.perform(withToken(get("/api/appointments?status=CANCELLED"), receptionist))
                .andExpect(jsonPath("$.data", hasSize(0)));

        String doctorToken = tokenFor(createUser(Role.DOCTOR, other, true));
        mockMvc.perform(withToken(get("/api/appointments"), doctorToken))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].doctorName").value("Dr. Other Scope"));
    }

    @Test
    void doctorCannotBookOrCancelAndOnlyAdminDeletes() throws Exception {
        long id = book(patient, "09:00");
        String doctorToken = tokenFor(createUser(Role.DOCTOR, doctor, true));

        mockMvc.perform(json(post("/api/appointments"), doctorToken, booking(otherPatient, futureDate, "10:00")))
                .andExpect(status().isForbidden());
        mockMvc.perform(json(patch("/api/appointments/" + id + "/status"), doctorToken, Map.of("status", "CANCELLED")))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(delete("/api/appointments/" + id), receptionist))
                .andExpect(status().isForbidden());
        mockMvc.perform(withToken(delete("/api/appointments/" + id), adminToken()))
                .andExpect(status().isOk());

        List<Appointment> remaining = appointmentRepository.findAll();
        assertThat(remaining).noneMatch(a -> a.getId().equals(id));
    }
}
