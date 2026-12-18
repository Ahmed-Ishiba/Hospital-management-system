/*
 * Consultation.java - one medical visit record tied to an appointment, patient and doctor.
 * Symptoms, vitals, tests and diagnosis can be edited until complete() is called; a
 * diagnosis is required to complete, and a completed consultation becomes read-only.
 */
package careflow.domain.care;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Consultation
{
    private final String id;
    private final String appointmentId;
    private final String patientId;
    private final String doctorId;
    private final LocalDateTime createdAt;

    private String symptoms;
    private String diagnosis;
    private final List<String> vitals;
    private final List<String> tests;
    private boolean completed;

    public Consultation(
            String id,
            String appointmentId,
            String patientId,
            String doctorId,
            LocalDateTime createdAt
    ) {
        this.id = requireNonBlank(id, "id");
        this.appointmentId = requireNonBlank(appointmentId, "appointmentId");
        this.patientId = requireNonBlank(patientId, "patientId");
        this.doctorId = requireNonBlank(doctorId, "doctorId");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.symptoms = "";
        this.diagnosis = "";
        this.vitals = new ArrayList<>();
        this.tests = new ArrayList<>();
        this.completed = false;
    }

    public void setSymptoms(String symptoms)
    {
        ensureEditable();
        this.symptoms = (symptoms == null) ? "" : symptoms.trim();
    }

    public void addVitals(String vitalEntry)
    {
        ensureEditable();
        String cleaned = requireNonBlank(vitalEntry, "vitalEntry").trim();
        this.vitals.add(cleaned);
    }

    public void addTest(String testName)
    {
        ensureEditable();
        String cleaned = requireNonBlank(testName, "testName").trim();
        this.tests.add(cleaned);
    }

    public void setDiagnosis(String diagnosis)
    {
        ensureEditable();
        this.diagnosis = (diagnosis == null) ? "" : diagnosis.trim();
    }

    public void complete()
    {
        if (completed)
        {
            return;
        }
        if (diagnosis == null || diagnosis.isBlank())
        {
            throw new IllegalStateException("Cannot complete consultation without a diagnosis");
        }
        this.completed = true;
    }

    private void ensureEditable()
    {
        if (completed)
        {
            throw new IllegalStateException("Consultation is already completed and read-only");
        }
    }

    public String getId()
    {
        return id;
    }

    public String getAppointmentId()
    {
        return appointmentId;
    }

    public String getPatientId()
    {
        return patientId;
    }

    public String getDoctorId()
    {
        return doctorId;
    }

    public LocalDateTime getCreatedAt()
    {
        return createdAt;
    }

    public String getSymptoms()
    {
        return symptoms;
    }

    public String getDiagnosis()
    {
        return diagnosis;
    }

    public List<String> getVitals()
    {
        return Collections.unmodifiableList(vitals);
    }

    public List<String> getTests()
    {
        return Collections.unmodifiableList(tests);
    }

    public boolean isCompleted()
    {
        return completed;
    }

    private static String requireNonBlank(String value, String field)
    {
        if (value == null || value.isBlank())
        {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }
}
