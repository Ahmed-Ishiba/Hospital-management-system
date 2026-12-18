/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * Appointment.java - one booked visit tying a patient, a doctor and a time slot.
 * Lifecycle events delegate to the current AppointmentState; the state calls
 * setState(...) when a transition is allowed. Illegal events come back as
 * OperationResult failures (INVALID_TRANSITION) and leave the appointment unchanged.
 */
package careflow.domain.scheduling;

import careflow.core.validation.OperationResult;
import careflow.domain.scheduling.states.BookedState;

import java.time.LocalDateTime;
import java.util.Objects;

public class Appointment {

    private final String id;
    private final String patientId;
    private final String doctorId;
    private TimeSlot slot;
    private AppointmentState state;
    private final LocalDateTime createdAt;

    public Appointment(String id, String patientId, String doctorId,
            TimeSlot slot, LocalDateTime createdAt) {
        this(id, patientId, doctorId, slot, new BookedState(), createdAt);
    }

    /** Used when rehydrating an appointment with its stored state from appointments.csv. */
    public Appointment(String id, String patientId, String doctorId,
            TimeSlot slot, AppointmentState state, LocalDateTime createdAt) {
        this.id = requireText(id, "id");
        this.patientId = requireText(patientId, "patientId");
        this.doctorId = requireText(doctorId, "doctorId");
        this.slot = Objects.requireNonNull(slot, "slot cannot be null");
        this.state = Objects.requireNonNull(state, "state cannot be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt cannot be null");
    }

    public String getId() {
        return id;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public TimeSlot getSlot() {
        return slot;
    }

    public AppointmentState getState() {
        return state;
    }

    /** Status name for tables and CSV serialization (BOOKED, CHECKED_IN, ...). */
    public String getStatus() {
        return state.name();
    }

    public boolean isTerminal() {
        return state.isTerminal();
    }

    /** True while this appointment still reserves its slot (not cancelled or no-show). */
    public boolean holdsSlot() {
        String status = getStatus();
        return !"CANCELLED".equals(status) && !"NO_SHOW".equals(status);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OperationResult<Void> book() {
        return state.book(this);
    }

    public OperationResult<Void> checkIn() {
        return state.checkIn(this);
    }

    public OperationResult<Void> start() {
        return state.start(this);
    }

    public OperationResult<Void> complete() {
        return state.complete(this);
    }

    public OperationResult<Void> cancel() {
        return state.cancel(this);
    }

    public OperationResult<Void> reschedule(TimeSlot newSlot) {
        if (newSlot == null) {
            return OperationResult.failure(
                    careflow.core.validation.ResultCode.VALIDATION_ERROR,
                    "New slot is required.");
        }
        OperationResult<Void> result = state.reschedule(this, newSlot);
        if (result.isSuccessful()) {
            this.slot = newSlot;
        }
        return result;
    }

    /** Called by the state objects once a transition is approved. */
    public void setState(AppointmentState newState) {
        this.state = Objects.requireNonNull(newState, "newState cannot be null");
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be null or empty");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return id + " " + patientId + " -> " + doctorId + " " + slot.key() + " [" + getStatus() + "]";
    }
}
