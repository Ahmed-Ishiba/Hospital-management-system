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
import careflow.domain.pharmacy.Medication;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.StockItem;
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
import careflow.service.ConsultationService;
import careflow.service.DispensingService;
import careflow.service.PaymentService;
import careflow.service.QueueService;
import careflow.ui.LoginFrame;
import careflow.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
    private final Repository<Medication, String> medications;
    private final Repository<StockItem, String> stock;
    private final Repository<Prescription, String> prescriptions;
    private final Repository<Invoice, String> invoices;
    private final Repository<Payment, String> payments;

    private final PriceCalculator pricing;
    private final DispensingService dispensing;
    private final PaymentService paymentService;
    private final QueueService queueService;
    private final ConsultationService consultations;

    private String seedNotice;

    private CareFlowApp(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir");
        this.session = new Session(authorization);
        this.ids = new IdGenerator(dataDir, clock);

        this.users = new RepositoryFactory(dataDir).userRepository();
        PasswordHasher hasher = new PasswordHasher();
        seedUsers(users, hasher);
        this.auth = new AuthService(users, hasher, session);

        this.medications = new InMemoryRepository<>(Medication::getCode);
        this.stock = new InMemoryRepository<>(StockItem::getMedicationCode);
        this.prescriptions = new InMemoryRepository<>(Prescription::getId);
        this.invoices = new InMemoryRepository<>(Invoice::getId);
        this.payments = new InMemoryRepository<>(Payment::getId);

        this.pricing = buildPricing();
        this.dispensing = new DispensingService(prescriptions, stock, events, clock);
        this.paymentService = new PaymentService(invoices, payments, pricing, ids, events, clock);
        this.queueService = new QueueService();
        this.consultations = new ConsultationService();
        this.activityLog = new ActivityLog(events, clock);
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
                queueService, consultations);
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

    private static PriceCalculator buildPricing() {
        PriceCalculator base = new BasePriceCalculator();
        PriceCalculator discounted = DiscountDecorator.percent(base, new BigDecimal("0.10"));
        return new LimitGuardDecorator(base, discounted, new BigDecimal("500.00"));
    }

    private static String prettyRole(Role role) {
        String raw = role.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1).replace('_', ' ');
    }

    /**
     * Temporary in-memory store used until Member A supplies serializers and factory
     * methods for pharmacy and billing aggregates. User accounts already persist in
     * data/users.csv through the real CSV repository.
     */
    private static final class InMemoryRepository<T, ID> implements Repository<T, ID> {

        private final Map<ID, T> rows = new LinkedHashMap<>();
        private final Function<T, ID> idExtractor;

        private InMemoryRepository(Function<T, ID> idExtractor) {
            this.idExtractor = Objects.requireNonNull(idExtractor, "idExtractor");
        }

        @Override
        public synchronized List<T> findAll() {
            return new ArrayList<>(rows.values());
        }

        @Override
        public synchronized Optional<T> findById(ID id) {
            return id == null ? Optional.empty() : Optional.ofNullable(rows.get(id));
        }

        @Override
        public synchronized Optional<T> findBy(Predicate<T> predicate) {
            Objects.requireNonNull(predicate, "predicate");
            return rows.values().stream().filter(predicate).findFirst();
        }

        @Override
        public synchronized void save(T entity) {
            Objects.requireNonNull(entity, "entity");
            ID id = Objects.requireNonNull(idExtractor.apply(entity), "entity ID");
            rows.put(id, entity);
        }

        @Override
        public synchronized void delete(ID id) {
            if (id != null) {
                rows.remove(id);
            }
        }
    }
}
