/*
 * CareFlow - Smart Hospital Management System
 * OWNER: Member B - patients, doctors, departments and appointments
 *
 * AppointmentService.java - books, reschedules and cancels appointments.
 * book() runs the validation chain (permission -> active patient -> active doctor ->
 * schedule -> slot free) and stores the appointment in the same synchronized call so
 * two clerks cannot grab the same slot (the second gets SLOT_TAKEN). It publishes
 * AppointmentBooked / AppointmentCancelled and exposes freeSlots() and appointmentsOn().
 */
package careflow.service;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.AppointmentBooked;
import careflow.domain.scheduling.AppointmentCancelled;
import careflow.domain.scheduling.SlotAllocationStrategy;
import careflow.domain.scheduling.TimeSlot;
import careflow.persistence.Repository;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;
import careflow.security.Permission;
import careflow.security.Session;
import careflow.service.validation.DoctorActiveHandler;
import careflow.service.validation.PatientActiveHandler;
import careflow.service.validation.PermissionHandler;
import careflow.service.validation.ScheduleHandler;
import careflow.service.validation.SlotFreeHandler;
import careflow.service.validation.ValidationHandler;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class AppointmentService {

    private final Repository<Appointment, String> appointments;
    private final Repository<Patient, String> patients;
    private final Repository<Doctor, String> doctors;
    private final SlotAllocationStrategy slotStrategy;
    private final IdGenerator ids;
    private final EventBus events;
    private final Clock clock;
    private final Session session;

    public AppointmentService(Repository<Appointment, String> appointments,
            Repository<Patient, String> patients,
            Repository<Doctor, String> doctors,
            SlotAllocationStrategy slotStrategy,
            IdGenerator ids,
            EventBus events,
            Clock clock,
            Session session) {
        this.appointments = Objects.requireNonNull(appointments, "appointments");
        this.patients = Objects.requireNonNull(patients, "patients");
        this.doctors = Objects.requireNonNull(doctors, "doctors");
        this.slotStrategy = Objects.requireNonNull(slotStrategy, "slotStrategy");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.session = session;
    }

    public synchronized OperationResult<Appointment> book(String patientId, String doctorId,
            LocalDate date, LocalTime start) {
        if (patientId == null || patientId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Patient is required.");
        }
        if (doctorId == null || doctorId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Doctor is required.");
        }
        if (date == null || start == null) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Date and start time are required.");
        }

        Patient patient = patients.findById(patientId.trim()).orElse(null);
        if (patient == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Patient " + patientId + " not found.");
        }
        Doctor doctor = doctors.findById(doctorId.trim()).orElse(null);
        if (doctor == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Doctor " + doctorId + " not found.");
        }

        TimeSlot slot = new TimeSlot(doctor.getId(), date, start);
        OperationResult<Void> check = validateBooking(patient, doctor, slot, null);
        if (!check.isSuccessful()) {
            return OperationResult.failure(check.code(), check.message());
        }

        String id = ids.next("APT");
        Appointment appointment = new Appointment(id, patient.getId(), doctor.getId(), slot, clock.now());
        OperationResult<Void> booked = appointment.book();
        if (!booked.isSuccessful()) {
            return OperationResult.failure(booked.code(), booked.message());
        }
        appointments.save(appointment);
        events.publish(new AppointmentBooked(id, patient.getId(), doctor.getId(),
                date, start, clock.now()));
        return OperationResult.success(appointment, "Appointment " + id + " booked.");
    }

    public synchronized OperationResult<Appointment> reschedule(String appointmentId, TimeSlot newSlot) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "Appointment ID is required.");
        }
        if (newSlot == null) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR, "New slot is required.");
        }
        Appointment appointment = appointments.findById(appointmentId.trim()).orElse(null);
        if (appointment == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Appointment " + appointmentId + " not found.");
        }
        if (!appointment.getStatus().equals("BOOKED")) {
            return OperationResult.failure(ResultCode.INVALID_TRANSITION,
                    "Only BOOKED appointments can be rescheduled (current: " + appointment.getStatus() + ").");
        }

        Patient patient = patients.findById(appointment.getPatientId()).orElse(null);
        if (patient == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Patient " + appointment.getPatientId() + " not found.");
        }
        Doctor doctor = doctors.findById(newSlot.getDoctorId()).orElse(null);
        if (doctor == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Doctor " + newSlot.getDoctorId() + " not found.");
        }
        if (!doctor.getId().equals(appointment.getDoctorId())) {
            return OperationResult.failure(ResultCode.VALIDATION_ERROR,
                    "An appointment can only be rescheduled with the same doctor.");
        }

        OperationResult<Void> check = validateBooking(patient, doctor, newSlot, appointment.getId());
        if (!check.isSuccessful()) {
            return OperationResult.failure(check.code(), check.message());
        }

        OperationResult<Void> moved = appointment.reschedule(newSlot);
        if (!moved.isSuccessful()) {
            return OperationResult.failure(moved.code(), moved.message());
        }
        appointments.save(appointment);
        return OperationResult.success(appointment, "Appointment " + appointment.getId() + " rescheduled.");
    }

    public synchronized OperationResult<Appointment> cancel(String appointmentId) {
        Appointment appointment = appointmentId == null ? null
                : appointments.findById(appointmentId.trim()).orElse(null);
        if (appointment == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Appointment " + appointmentId + " not found.");
        }
        OperationResult<Void> cancelled = appointment.cancel();
        if (!cancelled.isSuccessful()) {
            return OperationResult.failure(cancelled.code(), cancelled.message());
        }
        appointments.save(appointment);
        events.publish(new AppointmentCancelled(appointment.getId(), clock.now()));
        return OperationResult.success(appointment, "Appointment " + appointment.getId() + " cancelled.");
    }

    public synchronized OperationResult<Appointment> checkIn(String appointmentId) {
        return transition(appointmentId, "check in");
    }

    public synchronized OperationResult<Appointment> start(String appointmentId) {
        return transition(appointmentId, "start");
    }

    public synchronized OperationResult<Appointment> complete(String appointmentId) {
        return transition(appointmentId, "complete");
    }

    /** Marks an appointment as no-show (queue no-show path). */
    public synchronized OperationResult<Appointment> markNoShow(String appointmentId) {
        Appointment appointment = appointmentId == null ? null
                : appointments.findById(appointmentId.trim()).orElse(null);
        if (appointment == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Appointment " + appointmentId + " not found.");
        }
        if (appointment.isTerminal()) {
            return OperationResult.failure(ResultCode.INVALID_TRANSITION,
                    "Appointment " + appointment.getId() + " is already " + appointment.getStatus() + ".");
        }
        appointment.setState(new careflow.domain.scheduling.states.NoShowState());
        appointments.save(appointment);
        return OperationResult.success(appointment, "Appointment " + appointment.getId() + " marked no-show.");
    }

    private OperationResult<Appointment> transition(String appointmentId, String action) {
        Appointment appointment = appointmentId == null ? null
                : appointments.findById(appointmentId.trim()).orElse(null);
        if (appointment == null) {
            return OperationResult.failure(ResultCode.NOT_FOUND, "Appointment " + appointmentId + " not found.");
        }
        OperationResult<Void> moved = switch (action) {
            case "check in" -> appointment.checkIn();
            case "start" -> appointment.start();
            case "complete" -> appointment.complete();
            default -> throw new IllegalArgumentException("Unknown action: " + action);
        };
        if (!moved.isSuccessful()) {
            return OperationResult.failure(moved.code(), moved.message());
        }
        appointments.save(appointment);
        return OperationResult.success(appointment, "Appointment " + appointment.getId() + " " + action + " done.");
    }

    /** Every free slot in the doctor's schedule for that date. */
    public List<TimeSlot> freeSlots(String doctorId, LocalDate date) {
        if (doctorId == null || doctorId.isBlank() || date == null) {
            return List.of();
        }
        Doctor doctor = doctors.findById(doctorId.trim()).orElse(null);
        if (doctor == null || !doctor.isActive()) {
            return List.of();
        }
        Set<LocalTime> taken = takenTimes(doctor.getId(), date, null);
        List<TimeSlot> free = new ArrayList<>();
        for (LocalTime start : doctor.slotsOn(date)) {
            if (!taken.contains(start)) {
                free.add(new TimeSlot(doctor.getId(), date, start));
            }
        }
        return free;
    }

    /** Earliest free start time picked by the injected SlotAllocationStrategy. */
    public Optional<LocalTime> nextAvailableStart(String doctorId, LocalDate date) {
        if (doctorId == null || doctorId.isBlank() || date == null) {
            return Optional.empty();
        }
        Doctor doctor = doctors.findById(doctorId.trim()).orElse(null);
        if (doctor == null || !doctor.isActive()) {
            return Optional.empty();
        }
        Set<LocalTime> taken = takenTimes(doctor.getId(), date, null);
        return Optional.ofNullable(slotStrategy.choose(doctor, date, taken));
    }

    public List<Appointment> appointmentsOn(LocalDate date) {
        if (date == null) {
            return List.of();
        }
        List<Appointment> result = new ArrayList<>();
        for (Appointment appointment : appointments.findAll()) {
            if (appointment.getSlot().getDate().equals(date)) {
                result.add(appointment);
            }
        }
        result.sort(Comparator
                .comparing((Appointment appointment) -> appointment.getSlot().getStart())
                .thenComparing(Appointment::getId));
        return result;
    }

    public Optional<Appointment> find(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return Optional.empty();
        }
        return appointments.findById(appointmentId.trim());
    }

    public List<Appointment> all() {
        return new ArrayList<>(appointments.findAll());
    }

    private OperationResult<Void> validateBooking(Patient patient, Doctor doctor,
            TimeSlot slot, String excludeAppointmentId) {
        ValidationHandler patientHandler = new PatientActiveHandler(patient);
        ValidationHandler doctorHandler = new DoctorActiveHandler(doctor);
        ValidationHandler scheduleHandler = new ScheduleHandler(doctor, slot.getDate(), slot.getStart());
        ValidationHandler slotHandler = new SlotFreeHandler(appointments, slot, excludeAppointmentId);
        patientHandler.setNext(doctorHandler).setNext(scheduleHandler).setNext(slotHandler);

        ValidationHandler head = patientHandler;
        if (session != null) {
            head = new PermissionHandler(session, Permission.MANAGE_APPOINTMENTS);
            head.setNext(patientHandler);
        }
        return head.handle();
    }

    private Set<LocalTime> takenTimes(String doctorId, LocalDate date, String excludeAppointmentId) {
        Set<LocalTime> taken = new HashSet<>();
        for (Appointment existing : appointments.findAll()) {
            if (!existing.holdsSlot()) {
                continue;
            }
            if (excludeAppointmentId != null && excludeAppointmentId.equals(existing.getId())) {
                continue;
            }
            TimeSlot existingSlot = existing.getSlot();
            if (existingSlot.getDoctorId().equals(doctorId) && existingSlot.getDate().equals(date)) {
                taken.add(existingSlot.getStart());
            }
        }
        return taken;
    }
}
