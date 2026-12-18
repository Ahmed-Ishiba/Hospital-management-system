package careflow.platform;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public class SystemConfiguration {

    private final Path file;

    private String hospitalName = "CareFlow Hospital";
    private double discountLimit = 20.0;
    private int queuePriorityWeight = 1;
    private int queueWaitingWeight = 1;
    private int noResponseLimit = 3;

    public SystemConfiguration(Path file) {
        if (file == null) {
            throw new IllegalArgumentException(
                    "Configuration file cannot be null.");
        }

        this.file = file;
        load();
    }

    public synchronized String getHospitalName() {
        return hospitalName;
    }

    public synchronized double getDiscountLimit() {
        return discountLimit;
    }

    public synchronized int getQueuePriorityWeight() {
        return queuePriorityWeight;
    }

    public synchronized int getQueueWaitingWeight() {
        return queueWaitingWeight;
    }

    public synchronized int getNoResponseLimit() {
        return noResponseLimit;
    }

    public synchronized void update(
            String hospitalName,
            double discountLimit,
            int queuePriorityWeight,
            int queueWaitingWeight,
            int noResponseLimit) {

        if (hospitalName == null || hospitalName.isBlank()) {
            throw new IllegalArgumentException(
                    "Hospital name cannot be empty.");
        }

        if (!Double.isFinite(discountLimit)
                || discountLimit < 0 || discountLimit > 100) {
            throw new IllegalArgumentException(
                    "Discount limit must be between 0 and 100.");
        }

        if (queuePriorityWeight < 0 || queueWaitingWeight < 0) {
            throw new IllegalArgumentException(
                    "Queue weights cannot be negative.");
        }

        if (queuePriorityWeight == 0 && queueWaitingWeight == 0) {
            throw new IllegalArgumentException(
                    "At least one queue weight must be greater than zero.");
        }

        if (noResponseLimit < 1) {
            throw new IllegalArgumentException(
                    "No-response limit must be at least 1.");
        }

        String oldName = this.hospitalName;
        double oldDiscount = this.discountLimit;
        int oldPriorityWeight = this.queuePriorityWeight;
        int oldWaitingWeight = this.queueWaitingWeight;
        int oldNoResponseLimit = this.noResponseLimit;

        this.hospitalName = hospitalName.trim();
        this.discountLimit = discountLimit;
        this.queuePriorityWeight = queuePriorityWeight;
        this.queueWaitingWeight = queueWaitingWeight;
        this.noResponseLimit = noResponseLimit;

        try {
            save();
        } catch (RuntimeException exception) {
            this.hospitalName = oldName;
            this.discountLimit = oldDiscount;
            this.queuePriorityWeight = oldPriorityWeight;
            this.queueWaitingWeight = oldWaitingWeight;
            this.noResponseLimit = oldNoResponseLimit;
            throw exception;
        }
    }

    private synchronized void load() {

        if (!Files.exists(file)) {
            save();
            return;
        }

        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);

            hospitalName = properties.getProperty(
                    "hospitalName", hospitalName);

            discountLimit = Double.parseDouble(
                    properties.getProperty(
                            "discountLimit",
                            Double.toString(discountLimit)));

            queuePriorityWeight = Integer.parseInt(
                    properties.getProperty(
                            "queuePriorityWeight",
                            Integer.toString(queuePriorityWeight)));

            queueWaitingWeight = Integer.parseInt(
                    properties.getProperty(
                            "queueWaitingWeight",
                            Integer.toString(queueWaitingWeight)));

            noResponseLimit = Integer.parseInt(
                    properties.getProperty(
                            "noResponseLimit",
                            Integer.toString(noResponseLimit)));

            validateLoadedValues();

        } catch (IOException | NumberFormatException exception) {
            throw new IllegalStateException(
                    "Could not load system configuration.", exception);
        }
    }

    private void validateLoadedValues() {

        if (hospitalName == null || hospitalName.isBlank()
                || !Double.isFinite(discountLimit)
                || discountLimit < 0 || discountLimit > 100
                || queuePriorityWeight < 0
                || queueWaitingWeight < 0
                || (queuePriorityWeight == 0
                    && queueWaitingWeight == 0)
                || noResponseLimit < 1) {

            throw new IllegalStateException(
                    "The system configuration contains invalid values.");
        }
    }

    private synchronized void save() {

        Properties properties = new Properties();

        properties.setProperty("hospitalName", hospitalName);
        properties.setProperty(
                "discountLimit", Double.toString(discountLimit));
        properties.setProperty(
                "queuePriorityWeight",
                Integer.toString(queuePriorityWeight));
        properties.setProperty(
                "queueWaitingWeight",
                Integer.toString(queueWaitingWeight));
        properties.setProperty(
                "noResponseLimit", Integer.toString(noResponseLimit));

        Path absoluteFile = file.toAbsolutePath();
        Path parent = absoluteFile.getParent();

        Path temporaryFile = absoluteFile.resolveSibling(
                absoluteFile.getFileName() + ".tmp");

        try {

            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (OutputStream output =
                         Files.newOutputStream(temporaryFile)) {
                properties.store(output, "CareFlow system configuration");
            }

            try {
                Files.move(
                        temporaryFile,
                        absoluteFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporaryFile,
                        absoluteFile,
                        StandardCopyOption.REPLACE_EXISTING);
            }

        } catch (IOException exception) {

            try {
                Files.deleteIfExists(temporaryFile);
            } catch (IOException ignored) {
                // Preserve the original save exception.
            }

            throw new IllegalStateException(
                    "Could not save system configuration.", exception);
        }
    }
}