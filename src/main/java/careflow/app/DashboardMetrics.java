/*
 * DashboardMetrics.java - MetricProvider implementations for the dashboard.
 * Lives in the composition root so the dashboard and report code never import another
 * module's domain package. Each provider reads only repositories and service methods.
 *
 * Metric keys (read by DashboardPanel through DashboardService):
 *   patients.total, appointments.today, appointments.schedule, queue.waiting,
 *   revenue.today, revenue.weekly, inventory.lowStock
 */
package careflow.app;

import careflow.dashboard.MetricProvider;
import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.care.QueueEntry;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.StockItem;
import careflow.domain.scheduling.Appointment;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.service.AppointmentService;
import careflow.service.QueueService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class DashboardMetrics {

    private DashboardMetrics() {
    }

    /** Patients, today's appointments and today's schedule lines. */
    static MetricProvider scheduling(Repository<Patient, String> patients,
            Repository<Doctor, String> doctors,
            AppointmentService appointments,
            Clock clock) {
        Objects.requireNonNull(patients, "patients");
        Objects.requireNonNull(doctors, "doctors");
        Objects.requireNonNull(appointments, "appointments");
        Objects.requireNonNull(clock, "clock");
        return () -> {
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("patients.total", patients.findAll().size());

            List<Appointment> today = appointments.appointmentsOn(clock.today());
            metrics.put("appointments.today", today.size());

            List<String> lines = new ArrayList<>();
            for (Appointment appointment : today) {
                String patientName = patients.findById(appointment.getPatientId())
                        .map(Patient::getName).orElse(appointment.getPatientId());
                String doctorName = doctors.findById(appointment.getDoctorId())
                        .map(Doctor::getName).orElse(appointment.getDoctorId());
                lines.add(appointment.getSlot().getStart() + "  " + patientName
                        + " with " + doctorName + "  [" + appointment.getStatus() + "]");
            }
            metrics.put("appointments.schedule", lines);
            return metrics;
        };
    }

    /** Number of patients currently waiting in the queue. */
    static MetricProvider queue(QueueService queueService) {
        Objects.requireNonNull(queueService, "queueService");
        return () -> {
            long waiting = queueService.queueView().stream().filter(QueueEntry::isWaiting).count();
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("queue.waiting", (int) waiting);
            return metrics;
        };
    }

    /** Money collected today and per day over the last seven days. */
    static MetricProvider revenue(Repository<Invoice, String> invoices, Clock clock) {
        Objects.requireNonNull(invoices, "invoices");
        Objects.requireNonNull(clock, "clock");
        return () -> {
            LocalDate today = clock.today();
            Map<LocalDate, BigDecimal> weekly = new LinkedHashMap<>();
            for (int offset = 6; offset >= 0; offset--) {
                weekly.put(today.minusDays(offset), BigDecimal.ZERO);
            }
            for (Invoice invoice : invoices.findAll()) {
                for (Payment payment : invoice.getPayments()) {
                    LocalDate paidOn = payment.getPaidAt().toLocalDate();
                    if (weekly.containsKey(paidOn)) {
                        weekly.merge(paidOn, payment.getAmount(), BigDecimal::add);
                    }
                }
            }
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("revenue.today", weekly.get(today));
            metrics.put("revenue.weekly", weekly);
            return metrics;
        };
    }

    /** Stock lines at or below their reorder level. */
    static MetricProvider inventory(Repository<Medication, String> medications,
            Repository<StockItem, String> stock) {
        Objects.requireNonNull(medications, "medications");
        Objects.requireNonNull(stock, "stock");
        return () -> {
            Map<String, Medication> byCode = new HashMap<>();
            for (Medication medication : medications.findAll()) {
                byCode.put(medication.getCode(), medication);
            }
            List<StockItem> low = new ArrayList<>();
            for (StockItem item : stock.findAll()) {
                if (item.isLow()) {
                    low.add(item);
                }
            }
            low.sort(Comparator.comparing(StockItem::getMedicationCode));

            List<String> lines = new ArrayList<>();
            for (StockItem item : low) {
                Medication medication = byCode.get(item.getMedicationCode());
                lines.add(item.getMedicationCode() + "  "
                        + (medication == null ? "-" : medication.getName())
                        + ": " + item.available() + " left (reorder at " + item.getReorderLevel() + ")");
            }
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("inventory.lowStock", lines);
            return metrics;
        };
    }
}
