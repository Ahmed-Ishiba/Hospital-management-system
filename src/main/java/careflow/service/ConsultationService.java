/*
 * ConsultationService.java - in-memory manager for consultation visits.
 * start() opens a draft; symptoms, vitals, tests and diagnosis are saved on it; complete()
 * requires a diagnosis and files the visit into the MedicalRecord; revertConsultation()
 * removes a draft when a later step of visit completion fails.
 */
package careflow.service;

import careflow.domain.care.Consultation;
import careflow.domain.care.MedicalRecord;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ConsultationService
{

    private final MedicalRecord medicalRecord;
    private final List<Consultation> consultations = new ArrayList<>();
    private int nextConsultationNumber = 1;

    public ConsultationService()
    {
        this(new MedicalRecord());
    }

    public ConsultationService(MedicalRecord medicalRecord)
    {
        this.medicalRecord = Objects.requireNonNull(medicalRecord, "medicalRecord must not be null");
    }

    public Consultation start(String appointmentId, String patientId, String doctorId)
    {
        String id = "C-" + nextConsultationNumber;
        nextConsultationNumber = nextConsultationNumber + 1;

        Consultation consultation = new Consultation(
                id,
                appointmentId,
                patientId,
                doctorId,
                LocalDateTime.now()
        );
        consultations.add(consultation);
        return consultation;
    }

    public void saveSymptoms(String consultationId, String symptoms)
    {
        Consultation consultation = getRequiredConsultation(consultationId);
        consultation.setSymptoms(symptoms);
    }

    public void saveVitals(String consultationId, String vitalEntry)
    {
        Consultation consultation = getRequiredConsultation(consultationId);
        consultation.addVitals(vitalEntry);
    }

    public void addTests(String consultationId, List<String> tests)
    {
        Consultation consultation = getRequiredConsultation(consultationId);
        if (tests == null)
        {
            throw new IllegalArgumentException("tests list must not be null");
        }
        for (String test : tests)
        {
            consultation.addTest(test);
        }
    }

    public void saveDiagnosis(String consultationId, String diagnosis)
    {
        Consultation consultation = getRequiredConsultation(consultationId);
        consultation.setDiagnosis(diagnosis);
    }

    public Consultation complete(String consultationId)
    {
        Consultation consultation = getRequiredConsultation(consultationId);
        if (consultation.getDiagnosis() == null || consultation.getDiagnosis().isBlank())
        {
            throw new IllegalStateException("CONSULTATION_INCOMPLETE: diagnosis is required before completing");
        }
        consultation.complete();
        medicalRecord.add(consultation);
        return consultation;
    }

    public List<Consultation> history(String patientId)
    {
        return medicalRecord.consultationsOf(patientId);
    }

    public Consultation findById(String consultationId)
    {
        if (consultationId == null || consultationId.isBlank())
        {
            return null;
        }
        for (Consultation c : consultations)
        {
            if (c.getId().equals(consultationId.trim()))
            {
                return c;
            }
        }
        return null;
    }

    private Consultation getRequiredConsultation(String consultationId)
    {
        Consultation consultation = findById(consultationId);
        if (consultation == null)
        {
            throw new IllegalArgumentException("Consultation not found: " + consultationId);
        }
        return consultation;
    }

    public void revertConsultation(String consultationId) {
        if (consultationId == null) {
            return;
        }
        for (int i = 0; i < consultations.size(); i++) {
            if (consultations.get(i).getId().equals(consultationId)) {
                consultations.remove(i);
                break;
            }
        }
        medicalRecord.removeById(consultationId);
    }
}
