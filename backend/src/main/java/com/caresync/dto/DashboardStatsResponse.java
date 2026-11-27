package com.caresync.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Everything the dashboard shows, calculated from the database at request time.
 * "scope" is CLINIC for admin/receptionist and DOCTOR for a doctor (only their own data).
 */
public record DashboardStatsResponse(
        String scope,
        long totalPatients,
        long totalDoctors,
        long activeDoctors,
        long todayAppointments,
        long upcomingAppointments,
        long scheduledAppointments,
        long confirmedAppointments,
        long completedAppointments,
        long cancelledAppointments,
        Map<String, Long> statusBreakdown,
        List<DailyCount> nextSevenDays,
        List<DoctorAvailabilitySummary> doctorAvailability) {

    public record DailyCount(LocalDate date, long count) {
    }

    public record DoctorAvailabilitySummary(
            Long doctorId,
            String doctorName,
            String specialization,
            boolean active,
            boolean workingToday,
            String todayHours,
            long bookedToday,
            int totalSlotsToday) {
    }
}
