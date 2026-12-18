package careflow.persistence;

// Creates repositories using the configured data directory and CSV storage.

import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.care.QueueEntry;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.StockItem;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.scheduling.Appointment;
import careflow.security.User;

import java.nio.file.Path;
import java.util.Objects;

public class RepositoryFactory {

    private final Path dataDirectory;
    private final StorageAdapter storage;

    public RepositoryFactory(Path dataDirectory) {
        this(dataDirectory, new CsvStorageAdapter());
    }

    public RepositoryFactory(
            Path dataDirectory,
            StorageAdapter storage) {

        this.dataDirectory = Objects.requireNonNull(
                dataDirectory,
                "dataDirectory"
        );

        this.storage = Objects.requireNonNull(
                storage,
                "storage"
        );
    }

    public Repository<User, String> userRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("users.csv"),
                new UserCsvSerializer(),
                storage,
                User::getId
        );
    }

    public Repository<Patient, String> patientRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("patients.csv"),
                new PatientCsvSerializer(),
                storage,
                Patient::getId
        );
    }

    public Repository<Doctor, String> doctorRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("doctors.csv"),
                new DoctorCsvSerializer(),
                storage,
                Doctor::getId
        );
    }

    public Repository<Department, String> departmentRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("departments.csv"),
                new DepartmentCsvSerializer(),
                storage,
                Department::getId
        );
    }

    public Repository<Appointment, String> appointmentRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("appointments.csv"),
                new AppointmentCsvSerializer(),
                storage,
                Appointment::getId
        );
    }

    public Repository<Medication, String> medicationRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("medications.csv"),
                new MedicationCsvSerializer(),
                storage,
                Medication::getCode);
    }

    public Repository<StockItem, String> stockRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("stock.csv"),
                new StockItemCsvSerializer(),
                storage,
                StockItem::getMedicationCode);
    }

    public Repository<Prescription, String> prescriptionRepository() {
        return new PrescriptionRepository(
                dataDirectory.resolve("prescriptions.csv"),
                dataDirectory.resolve("prescription_items.csv"),
                new PrescriptionCsvSerializer(),
                storage,
                Prescription::getId);
    }

    public Repository<Invoice, String> invoiceRepository() {
        Repository<Payment, String> paymentRepo = paymentRepository();
        return new InvoiceRepository(
                dataDirectory.resolve("invoices.csv"),
                dataDirectory.resolve("invoice_items.csv"),
                dataDirectory.resolve("payments.csv"),
                new InvoiceCsvSerializer(),
                storage,
                Invoice::getId,
                paymentRepo);
    }

    public Repository<QueueEntry, String> queueRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("queue.csv"),
                new QueueEntryCsvSerializer(),
                storage,
                QueueEntry::getId);
    }

    public Repository<Payment, String> paymentRepository() {
        return new FileRepository<>(
                dataDirectory.resolve("payments.csv"),
                new PaymentCsvSerializer(),
                storage,
                Payment::getId);
    }
}