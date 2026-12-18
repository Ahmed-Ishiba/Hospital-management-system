/*
 * ReportSources.java - turns repository data into ReportRow lists for the three reports.
 * Kept in the composition root so ReportGenerator stays free of domain imports.
 */
package careflow.app;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.StockItem;
import careflow.domain.scheduling.Appointment;
import careflow.persistence.Repository;
import careflow.report.ReportRow;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

final class ReportSources {

    private ReportSources() {
    }

    /** One row per payment (the revenue report). */
    static Supplier<List<ReportRow>> revenue(Repository<Invoice, String> invoices) {
        return () -> paymentRows(invoices);
    }

    /** Appointments (amount 0) plus payments, so one report shows the day's activity. */
    static Supplier<List<ReportRow>> daily(Repository<Appointment, String> appointments,
            Repository<Patient, String> patients,
            Repository<Doctor, String> doctors,
            Repository<Invoice, String> invoices) {
        return () -> {
            List<ReportRow> rows = new ArrayList<>();
            for (Appointment appointment : appointments.findAll()) {
                String patientName = patients.findById(appointment.getPatientId())
                        .map(Patient::getName).orElse(appointment.getPatientId());
                String doctorName = doctors.findById(appointment.getDoctorId())
                        .map(Doctor::getName).orElse(appointment.getDoctorId());
                rows.add(new ReportRow(
                        appointment.getSlot().getDate(),
                        "Appointment",
                        appointment.getId(),
                        patientName + " with " + doctorName + " at " + appointment.getSlot().getStart(),
                        BigDecimal.ZERO,
                        appointment.getStatus()));
            }
            rows.addAll(paymentRows(invoices));
            return rows;
        };
    }

    /** Current stock levels; amount is the quantity available. */
    static Supplier<List<ReportRow>> stock(Repository<Medication, String> medications,
            Repository<StockItem, String> stock) {
        return () -> {
            Map<String, Medication> byCode = new HashMap<>();
            for (Medication medication : medications.findAll()) {
                byCode.put(medication.getCode(), medication);
            }
            List<ReportRow> rows = new ArrayList<>();
            for (StockItem item : stock.findAll()) {
                Medication medication = byCode.get(item.getMedicationCode());
                rows.add(new ReportRow(
                        null,
                        "Stock",
                        item.getMedicationCode(),
                        (medication == null ? item.getMedicationCode() : medication.describe())
                                + " (reorder at " + item.getReorderLevel() + ")",
                        BigDecimal.valueOf(item.available()),
                        item.isLow() ? "LOW" : "OK"));
            }
            return rows;
        };
    }

    private static List<ReportRow> paymentRows(Repository<Invoice, String> invoices) {
        List<ReportRow> rows = new ArrayList<>();
        for (Invoice invoice : invoices.findAll()) {
            for (Payment payment : invoice.getPayments()) {
                rows.add(new ReportRow(
                        payment.getPaidAt().toLocalDate(),
                        payment.getMethod().name(),
                        payment.getId(),
                        "Invoice: " + payment.getInvoiceId(),
                        payment.getAmount(),
                        "PAID"));
            }
        }
        return rows;
    }
}
