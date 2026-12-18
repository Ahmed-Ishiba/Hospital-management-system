/*
 * MedicalRecord.java - the completed consultation history of every patient.
 * Only completed consultations may be added; history is returned newest first, and
 * removeById() lets a failed visit completion roll back its draft entry.
 */
package careflow.domain.care;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class MedicalRecord {
    private final List<Consultation> consultations;

    public MedicalRecord() {
        this.consultations = new ArrayList<>();
    }

    public void add(Consultation consultation) {
        Objects.requireNonNull(consultation, "consultation must not be null");
        if (!consultation.isCompleted()) {
            throw new IllegalStateException("Only completed consultations can be added to medical record");
        }
        consultations.add(consultation);
    }

    public List<Consultation> consultationsOf(String patientId) {
        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("patientId must not be blank");
        }

        List<Consultation> result = new ArrayList<>();
        for (Consultation c : consultations) {
            if (patientId.equals(c.getPatientId())) {
                result.add(c);
            }
        }

        result.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
        return result;
    }

    public Consultation lastVisit(String patientId) {
        List<Consultation> patientVisits = consultationsOf(patientId);
        if (patientVisits.isEmpty()) {
            return null;
        }
        return patientVisits.get(0);
    }

    public void removeById(String consultationId)
    {
        if (consultationId == null)
        {
            return;
        }
        for (int i = 0; i < consultations.size(); i++)
        {
            if (consultations.get(i).getId().equals(consultationId))
            {
                consultations.remove(i);
                return;
            }
        }
    }
}
