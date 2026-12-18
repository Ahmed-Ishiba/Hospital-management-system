/*
 * CareFlowApp.java - the composition root of CareFlow.
 * It resolves the data folder, builds the CSV user repository and the in-memory demo
 * repositories for pharmacy and billing, wires the ID generator, event bus, services and
 * pricing stack, seeds one demo account per role on first run, and opens the login frame.
 * UI frames never construct persistence or services themselves; they receive them from here.
 */
package careflow.app;

import careflow.domain.billing.Invoice;
import careflow.domain.billing.Payment;
import careflow.domain.billing.pricing.BasePriceCalculator;
import careflow.domain.billing.pricing.DiscountDecorator;
import careflow.domain.billing.pricing.LimitGuardDecorator;
import careflow.domain.billing.pricing.PriceCalculator;
import careflow.domain.people.Department;
import careflow.domain.people.Doctor;
import careflow.domain.people.Patient;
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.StockItem;
import careflow.domain.scheduling.Appointment;
import careflow.domain.scheduling.LeastLoadedStrategy;
import careflow.domain.scheduling.SlotAllocationStrategy;
import careflow.persistence.Repository;
import careflow.persistence.RepositoryFactory;
import careflow.platform.ActivityLog;
import careflow.platform.Clock;
import careflow.platform.EventBus;
import careflow.platform.IdGenerator;
import careflow.platform.SystemClock;
import careflow.security.AuthService;
import careflow.security.AuthorizationService;
import careflow.security.PasswordHasher;
import careflow.security.Role;
import careflow.security.Session;
import careflow.security.User;
import careflow.service.AppointmentService;
import careflow.service.ConsultationService;
import careflow.service.DispensingService;
import careflow.service.DoctorService;
import careflow.service.PatientService;
import careflow.service.PaymentService;
import careflow.service.QueueService;
import careflow.dashboard.DashboardService;
import careflow.domain.care.PriorityThenArrivalPolicy;
import careflow.domain.care.QueueEntry;
import careflow.domain.people.PatientRegistered;
import careflow.platform.SystemConfiguration;
import careflow.platform.VisitCompleted;
import careflow.report.DailyReport;
import careflow.report.ReportGenerator;
import careflow.report.RevenueReport;
import careflow.report.StockReport;
import careflow.service.ConsultationFacade;
import careflow.ui.LoginFrame;
import careflow.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

public final class CareFlowApp {

    private record SeedAccount(String id, String username, String fullName, Role role, String password) {
    }

    private static final List<SeedAccount> DEMO_ACCOUNTS = List.of(
            new SeedAccount("USR-1001", "admin", "System Administrator", Role.ADMINISTRATOR, "Admin@123"),
            new SeedAccount("USR-1002", "reception", "Front Desk", Role.RECEPTIONIST, "Reception@123"),
            new SeedAccount("USR-1003", "doctor", "Dr. Demo", Role.DOCTOR, "Doctor@123"),
            new SeedAccount("USR-1004", "pharmacist", "Demo Pharmacist", Role.PHARMACIST, "Pharmacist@123"),
            new SeedAccount("USR-1005", "accountant", "Demo Accountant", Role.ACCOUNTANT, "Accountant@123"));

    private final Path dataDir;
    private final Clock clock = new SystemClock();
    private final EventBus events = new EventBus();
    private final AuthorizationService authorization = new AuthorizationService();
    private final Session session;
    private final AuthService auth;
    private final ActivityLog activityLog;
    private final IdGenerator ids;

    private final Repository<User, String> users;
    private final Repository<Patient, String> patients;
    private final Repository<Doctor, String> doctors;
    private final Repository<Department, String> departments;
    private final Repository<Appointment, String> appointments;
    private final Repository<Medication, String> medications;
    private final Repository<StockItem, String> stock;
    private final Repository<Prescription, String> prescriptions;
    private final Repository<Invoice, String> invoices;
    private final Repository<Payment, String> payments;

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AppointmentService appointmentService;
    private final PriceCalculator pricing;
    private final DispensingService dispensing;
    private final PaymentService paymentService;
    private final QueueService queueService;
    private final ConsultationService consultations;

    private final Repository<QueueEntry, String> queueEntries;
    private final PasswordHasher hasher;
    private final SystemConfiguration configuration;
    private final ConsultationFacade facade;
    private final DashboardService dashboard;
    private final List<ReportGenerator> reports;

    private String seedNotice;

    private CareFlowApp(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir");
        this.session = new Session(authorization);
        this.ids = new IdGenerator(dataDir, clock);

        RepositoryFactory factory = new RepositoryFactory(dataDir);
        this.users = factory.userRepository();
        this.patients = factory.patientRepository();
        this.doctors = factory.doctorRepository();
        this.departments = factory.departmentRepository();
        this.appointments = factory.appointmentRepository();
        this.medications = factory.medicationRepository();
        this.stock = factory.stockRepository();
        this.prescriptions = factory.prescriptionRepository();
        this.invoices = factory.invoiceRepository();
        this.payments = factory.paymentRepository();
        this.queueEntries = factory.queueRepository();
        this.configuration = new SystemConfiguration(dataDir.resolve("config.properties"));

        this.hasher = new PasswordHasher();
        seedUsers(users, hasher);
        this.auth = new AuthService(users, hasher, session);

        SlotAllocationStrategy slotStrategy = new LeastLoadedStrategy();
        this.patientService = new PatientService(patients, ids, events, clock);
        this.doctorService = new DoctorService(doctors, departments, ids);
        this.appointmentService = new AppointmentService(appointments, patients, doctors,
                slotStrategy, ids, events, clock, session);

        this.pricing = buildPricing();
        this.dispensing = new DispensingService(prescriptions, stock, events, clock);
        this.paymentService = new PaymentService(invoices, payments, pricing, ids, events, clock);
        // The queue is persisted in queue.csv and checks appointments in through AppointmentService.
        this.queueService = new QueueService(queueEntries, new PriorityThenArrivalPolicy(), appointmentService);
        this.consultations = new ConsultationService();
        ActivityLog log = new ActivityLog(events, clock);
        this.activityLog = log;
        events.subscribe(VisitCompleted.class,
                event -> log.record("System", "Visit completed", "A consultation was completed."));
        events.subscribe(PatientRegistered.class,
                event -> log.record("System", "Patient registered", "A new patient was added to the registry."));

        // One facade closes a visit across consultation, prescription, appointment and queue.
        this.facade = new ConsultationFacade(consultations, appointmentService, queueService,
                prescriptions, ids, events, clock);

        DashboardService dashboardService = new DashboardService(log);
        dashboardService.registerProvider(DashboardMetrics.scheduling(patients, doctors, appointmentService, clock));
        dashboardService.registerProvider(DashboardMetrics.queue(queueService));
        dashboardService.registerProvider(DashboardMetrics.revenue(invoices, clock));
        dashboardService.registerProvider(DashboardMetrics.inventory(medications, stock));
        this.dashboard = dashboardService;

        this.reports = List.of(
                new DailyReport(ReportSources.daily(appointments, patients, doctors, invoices)),
                new RevenueReport(ReportSources.revenue(invoices)),
                new StockReport(ReportSources.stock(medications, stock)));

        seedDemoData();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(CareFlowApp::start);
    }

    private static void start() {
        try {
            Path dataDir = resolveDataDir();
            Files.createDirectories(dataDir);
            new CareFlowApp(dataDir).launch();
        } catch (Exception exception) {
            exception.printStackTrace();
            JOptionPane.showMessageDialog(null, "Startup failed: " + exception.getMessage(),
                    "CareFlow", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static Path resolveDataDir() {
        String configured = System.getProperty("careflow.data");
        Path path = configured == null || configured.isBlank() ? Path.of("data") : Path.of(configured);
        return path.toAbsolutePath().normalize();
    }

    private void launch() {
        if (seedNotice != null) {
            JOptionPane.showMessageDialog(null, seedNotice, "CareFlow demo accounts",
                    JOptionPane.INFORMATION_MESSAGE);
        }
        showLogin();
    }

    private void showLogin() {
        LoginFrame loginFrame = new LoginFrame(auth, this::openMainFrame);
        loginFrame.setVisible(true);
    }

    private void openMainFrame(User user) {
        MainFrame.Services services = new MainFrame.Services(
                authorization, clock, events, activityLog,
                medications, stock, prescriptions, invoices,
                dispensing, paymentService, pricing, ids,
                queueService, consultations,
                patientService, doctorService, appointmentService,
                dashboard, reports, users, hasher, configuration, facade);
        MainFrame mainFrame = new MainFrame(auth, user, services, this::showLogin);
        mainFrame.setVisible(true);
    }

    private void seedUsers(Repository<User, String> repository, PasswordHasher hasher) {
        if (!repository.findAll().isEmpty()) {
            return;
        }
        StringBuilder notice = new StringBuilder("Demo accounts were created in users.csv:\n\n");
        for (SeedAccount account : DEMO_ACCOUNTS) {
            PasswordHasher.PasswordData data = hasher.hashPassword(account.password().toCharArray());
            User user = new User(account.id(), account.username(), account.fullName(), account.role(),
                    data.salt(), data.hash(), true);
            repository.save(user);
            notice.append(String.format("%-12s / %-16s (%s)%n",
                    account.username(), account.password(), prettyRole(account.role())));
        }
        notice.append("\nChange these temporary passwords before deployment.");
        seedNotice = notice.toString();
    }

    private void seedDemoData() {
        // Seed departments if empty
        if (departments.findAll().isEmpty()) {
            doctorService.addDepartment("Cardiology", "Heart and vascular care");
            doctorService.addDepartment("Neurology", "Brain and nervous system disorders");
            doctorService.addDepartment("Pediatrics", "Children's health services");
            doctorService.addDepartment("Orthopedics", "Bone and joint treatment");
            doctorService.addDepartment("General Medicine", "Primary care and general consultations");
        }

        // Seed doctors if empty
        if (doctors.findAll().isEmpty()) {
            var cardio = departments.findById("DEP-01").orElseThrow();
            var neuro = departments.findById("DEP-02").orElseThrow();
            var peds = departments.findById("DEP-03").orElseThrow();

            var schedule1 = new careflow.domain.people.WorkingSchedule(
                    java.util.EnumSet.of(java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.MONDAY,
                            java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.WEDNESDAY,
                            java.time.DayOfWeek.THURSDAY),
                    java.time.LocalTime.of(9, 0), 30, java.time.LocalTime.of(14, 0));
            var schedule2 = new careflow.domain.people.WorkingSchedule(
                    java.util.EnumSet.of(java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.MONDAY,
                            java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.WEDNESDAY,
                            java.time.DayOfWeek.THURSDAY),
                    java.time.LocalTime.of(10, 0), 30, java.time.LocalTime.of(15, 0));
            var schedule3 = new careflow.domain.people.WorkingSchedule(
                    java.util.EnumSet.of(java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.MONDAY,
                            java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.WEDNESDAY,
                            java.time.DayOfWeek.THURSDAY),
                    java.time.LocalTime.of(8, 0), 20, java.time.LocalTime.of(13, 0));

            doctorService.addDoctor("Dr. Ahmed Hassan", cardio.getId(), "Cardiology",
                    new BigDecimal("300.00"), schedule1);
            doctorService.addDoctor("Dr. Sara Mohamed", neuro.getId(), "Neurology",
                    new BigDecimal("350.00"), schedule2);
            doctorService.addDoctor("Dr. Omar Ali", peds.getId(), "Pediatrics",
                    new BigDecimal("250.00"), schedule3);
        }

        // Seed patients if empty
        if (patients.findAll().isEmpty()) {
            patientService.register("Fatma Mahmoud", "+201001234567",
                    java.time.LocalDate.of(1990, 5, 15), "123 Nile St, Cairo", "+201007654321");
            patientService.register("Mohamed Ibrahim", "+201002345678",
                    java.time.LocalDate.of(1985, 8, 22), "456 Pyramid Rd, Giza", "+201008765432");
            patientService.register("Aisha Khaled", "+201003456789",
                    java.time.LocalDate.of(2000, 1, 10), "789 Sphinx Ave, Alexandria", "+201009876543");
        }

        // Seed medications and stock if empty
        if (medications.findAll().isEmpty()) {
            seedMedications();
        }
    }

    private void seedMedications() {
        var meds = List.of(
                new careflow.domain.pharmacy.Medication("MED-001", "Paracetamol", "Tablet", "500mg", new BigDecimal("15.00")),
                new careflow.domain.pharmacy.Medication("MED-002", "Amoxicillin", "Capsule", "250mg", new BigDecimal("45.00")),
                new careflow.domain.pharmacy.Medication("MED-003", "Ibuprofen", "Tablet", "400mg", new BigDecimal("22.00")),
                new careflow.domain.pharmacy.Medication("MED-004", "Omeprazole", "Capsule", "20mg", new BigDecimal("35.00")),
                new careflow.domain.pharmacy.Medication("MED-005", "Metformin", "Tablet", "500mg", new BigDecimal("28.00")),
                new careflow.domain.pharmacy.Medication("MED-006", "Amlodipine", "Tablet", "5mg", new BigDecimal("40.00")),
                new careflow.domain.pharmacy.Medication("MED-007", "Atorvastatin", "Tablet", "20mg", new BigDecimal("55.00")),
                new careflow.domain.pharmacy.Medication("MED-008", "Cetirizine", "Tablet", "10mg", new BigDecimal("18.00")),
                new careflow.domain.pharmacy.Medication("MED-009", "Salbutamol", "Inhaler", "100mcg", new BigDecimal("65.00")),
                new careflow.domain.pharmacy.Medication("MED-010", "Insulin Glargine", "Injection", "100U/ml", new BigDecimal("180.00"))
        );
        var stockItems = Map.of(
                "MED-001", new careflow.domain.pharmacy.StockItem("MED-001", 500, 50),
                "MED-002", new careflow.domain.pharmacy.StockItem("MED-002", 200, 30),
                "MED-003", new careflow.domain.pharmacy.StockItem("MED-003", 300, 40),
                "MED-004", new careflow.domain.pharmacy.StockItem("MED-004", 150, 25),
                "MED-005", new careflow.domain.pharmacy.StockItem("MED-005", 400, 50),
                "MED-006", new careflow.domain.pharmacy.StockItem("MED-006", 180, 20),
                "MED-007", new careflow.domain.pharmacy.StockItem("MED-007", 120, 15),
                "MED-008", new careflow.domain.pharmacy.StockItem("MED-008", 250, 30),
                "MED-009", new careflow.domain.pharmacy.StockItem("MED-009", 80, 10),
                "MED-010", new careflow.domain.pharmacy.StockItem("MED-010", 30, 5)
        );
        for (var med : meds) {
            medications.save(med);
            stock.save(stockItems.get(med.getCode()));
        }
    }

    private static PriceCalculator buildPricing() {
        PriceCalculator base = new BasePriceCalculator();
        PriceCalculator discounted = DiscountDecorator.percent(base, new BigDecimal("0.10"));
        return new LimitGuardDecorator(base, discounted, new BigDecimal("500.00"));
    }

    private static String prettyRole(Role role) {
        String raw = role.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).replace('_', ' ');
    }
}
