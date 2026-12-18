package careflow.persistence;

// Converts department records to and from CSV rows (data/departments.csv).

import careflow.domain.people.Department;

import java.util.List;

public class DepartmentCsvSerializer implements Serializer<Department> {

    private static final String HEADER = "id,name,description";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(Department department) {
        return CsvFormat.encode(
                department.getId(),
                department.getName(),
                department.getDescription()
        );
    }

    @Override
    public Department fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 3) {
            throw new IllegalArgumentException(
                    "Expected 3 department fields, got " + fields.size()
            );
        }

        return new Department(fields.get(0), fields.get(1), fields.get(2));
    }
}
