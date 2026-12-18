/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member C - check-in, queue and medical consultation
 *
 * ConsultationFacade.java - closes a visit across the C, D and B modules.
 * completeVisit() writes the consultation draft, creates the prescription, moves the
 * appointment to COMPLETED, closes its queue entry and publishes VisitCompleted.
 * If a later step fails, the draft consultation and any saved prescription are reverted
 * so no partial visit is left behind.
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.care.Consultation;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.scheduling.Appointment;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;
import careflow.platform.VisitCompleted;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class ConsultationFacade {

    private final ConsultationService consultations;
    private final AppointmentService appointments;
    private final QueueService queue;
    private final Repository<Prescription, String> prescriptions;
    private final IdGenerator ids;
    private final EventBus events;
    private final Clock clock;

    public ConsultationFacade(ConsultationService consultations,
            AppointmentService appointments,
            QueueService queue,
            Repository<Prescription, String> prescriptions,
            IdGenerator ids,
            EventBus events,
            Clock clock) {
        this.consultations = Objects.requireNonNull(consultations, "consultations");
        this.appointments = Objects.requireNonNull(appointments, "appointments");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.prescriptions = Objects.requireNonNull(prescriptions, "prescriptions");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public synchronized OperationResult<Consultation> completeVisit(
            String appointmentId,
            String diagnosis,
            List<String> vitals,
            List<String> tests,
            List<String> prescriptionItems) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Appointment ID is required.");
        }
        if (diagnosis == null || diagnosis.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                    "Diagnosis is required before completing a visit.");
        }

        String cleanAppointmentId = appointmentId.trim();
        Appointment appointment = appointments.find(cleanAppointmentId).orElse(null);
        if (appointment == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND,
                    "Appointment " + cleanAppointmentId + " not found.");
        }

        Map<String, Integer> lines;
        try {
            lines = parsePrescriptionItems(prescriptionItems);
        } catch (IllegalArgumentException invalid) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, invalid.getMessage());
        }

        String status = appointment.getStatus();
        if ("CHECKED_IN".equals(status)) {
            OperationResult<Appointment> started = appointments.start(cleanAppointmentId);
            if (!started.isSuccessful()) {
                return OperationResult.failure(started.code(), started.message());
            }
        } else if (!"IN_CONSULTATION".equals(status)) {
            return OperationResult.failure(ResultCode.INVALID_TRANSITION,
                    "Appointment " + cleanAppointmentId + " is " + status
                            + "; it must be CHECKED_IN or IN_CONSULTATION to complete a visit.");
        }

        Consultation consultation = consultations.start(
                cleanAppointmentId, appointment.getPatientId(), appointment.getDoctorId());
        String savedPrescriptionId = null;
        try {
            if (vitals != null) {
                for (String vital : vitals) {
                    if (vital != null && !vital.isBlank()) {
                        consultations.saveVitals(consultation.getId(), vital.trim());
                    }
                }
            }
            if (tests != null) {
                consultations.addTests(consultation.getId(), tests);
            }
            consultations.saveDiagnosis(consultation.getId(), diagnosis.trim());

            if (!lines.isEmpty()) {
                Prescription prescription = new Prescription(
                        ids.next("RX"), cleanAppointmentId, appointment.getPatientId());
                for (Map.Entry<String, Integer> line : lines.entrySet()) {
                    prescription.addItem(line.getKey(), line.getValue());
                }
                prescriptions.save(prescription);
                savedPrescriptionId = prescription.getId();
            }

            OperationResult<Appointment> completed = appointments.complete(cleanAppointmentId);
            if (!completed.isSuccessful()) {
                rollback(savedPrescriptionId, consultation.getId());
                return OperationResult.failure(completed.code(), completed.message());
            }

            queue.closeByAppointment(cleanAppointmentId);
            consultations.complete(consultation.getId());

            events.publish(new VisitCompleted(cleanAppointmentId, appointment.getPatientId(),
                    appointment.getDoctorId(), consultation.getId(), clock.now()));
            return OperationResult.success(consultation,
                    "Visit completed for appointment " + cleanAppointmentId + ".");
        } catch (RuntimeException failure) {
            rollback(savedPrescriptionId, consultation.getId());
            throw failure;
        }
    }

    private void rollback(String prescriptionId, String consultationId) {
        if (prescriptionId != null) {
            prescriptions.delete(prescriptionId);
        }
        consultations.revertConsultation(consultationId);
    }

    private static Map<String, Integer> parsePrescriptionItems(List<String> items) {
        Map<String, Integer> lines = new LinkedHashMap<>();
        if (items == null) {
            return lines;
        }
        for (String raw : items) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            int separator = raw.lastIndexOf(':');
            if (separator <= 0 || separator == raw.length() - 1) {
                throw new IllegalArgumentException("Prescription line must look like CODE:QTY.");
            }
            String code = raw.substring(0, separator).trim();
            int quantity;
            try {
                quantity = Integer.parseInt(raw.substring(separator + 1).trim());
            } catch (NumberFormatException invalid) {
                throw new IllegalArgumentException("Quantity for " + code + " must be a whole number.");
            }
            if (code.isEmpty() || quantity <= 0) {
                throw new IllegalArgumentException("Prescription lines need a code and a positive quantity.");
            }
            lines.merge(code, quantity, Integer::sum);
        }
        return lines;
    }
}
