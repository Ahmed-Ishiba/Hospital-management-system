package careflow.persistence;

import careflow.core.exception.DataCorruptionException;
import careflow.core.exception.PersistenceException;
import careflow.domain.pharmacy.Prescription;
import careflow.domain.pharmacy.PrescriptionItem;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Custom repository for Prescription that loads items from a separate CSV file.
 */
public class PrescriptionRepository extends FileRepository<Prescription, String> {

    private final Path itemsFile;

    public PrescriptionRepository(
            Path prescriptionsFile,
            Path itemsFile,
            Serializer<Prescription> serializer,
            StorageAdapter storage,
            Function<Prescription, String> idExtractor) {

        super(prescriptionsFile, serializer, storage, idExtractor);
        this.itemsFile = itemsFile;
        // The parent constructor already called load() while itemsFile was still null.
        loadAndAttachItems();
    }

    @Override
    protected void load() {
        // Load prescriptions first (without items)
        super.load();
        // Then load and attach items (skipped during the parent constructor, see above)
        if (itemsFile != null) {
            loadAndAttachItems();
        }
    }

    private void loadAndAttachItems() {
        if (!Files.exists(itemsFile)) {
            return;
        }

        try {
            List<String> lines = Files.readAllLines(itemsFile, StandardCharsets.UTF_8);
            if (lines.isEmpty()) {
                return;
            }

            // Skip header
            Map<String, List<PrescriptionItem>> itemsByPrescription = new HashMap<>();

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i).trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] fields = line.split(",");
                if (fields.length != 4) {
                    continue;
                }

                String prescriptionId = fields[0];
                String medicationCode = fields[1];
                int requested = Integer.parseInt(fields[2]);
                int dispensed = Integer.parseInt(fields[3]);

                PrescriptionItem item = new PrescriptionItem(medicationCode, requested, dispensed);
                itemsByPrescription.computeIfAbsent(prescriptionId, k -> new ArrayList<>()).add(item);
            }

            // Rebuild prescriptions with their items
            Map<String, Prescription> rebuilt = new LinkedHashMap<>();
            for (Prescription rx : findAll()) {
                List<PrescriptionItem> items = itemsByPrescription.getOrDefault(rx.getId(), new ArrayList<>());
                Prescription rebuiltRx = new Prescription(
                        rx.getId(),
                        rx.getAppointmentId(),
                        rx.getPatientId(),
                        rx.getStatus(),
                        rx.getRejectReason(),
                        items
                );
                rebuilt.put(rx.getId(), rebuiltRx);
            }

            // Replace the entities map
            java.lang.reflect.Field entitiesField = FileRepository.class.getDeclaredField("entities");
            entitiesField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, Prescription> entitiesMap = (Map<String, Prescription>) entitiesField.get(this);
            entitiesMap.clear();
            entitiesMap.putAll(rebuilt);

        } catch (Exception e) {
            throw new PersistenceException("Could not load prescription items: " + itemsFile, e);
        }
    }

    @Override
    protected void persist() {
        super.persist();
        persistItems();
    }

    private void persistItems() {
        try {
            List<String> lines = new ArrayList<>();
            lines.add("prescriptionId,medicationCode,requested,dispensed");

            for (Prescription prescription : findAll()) {
                for (PrescriptionItem item : prescription.getItems()) {
                    lines.add(String.join(",",
                            prescription.getId(),
                            item.getMedicationCode(),
                            Integer.toString(item.getRequested()),
                            Integer.toString(item.getDispensed())));
                }
            }

            Files.write(itemsFile, lines, StandardCharsets.UTF_8);

        } catch (Exception e) {
            throw new PersistenceException("Could not write prescription items: " + itemsFile, e);
        }
    }
}