package careflow.persistence;

// Converts user records to and from CSV rows.

import careflow.security.Role;
import careflow.security.User;

import java.util.List;

public class UserCsvSerializer implements Serializer<User> {

    private static final String HEADER =
            "id,username,fullName,role,passwordSalt,passwordHash,active";

    @Override
    public String header() {
        return HEADER;
    }

    @Override
    public String toRow(User user) {
        return CsvFormat.encode(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.getPasswordSalt(),
                user.getPasswordHash(),
                Boolean.toString(user.isActive())
        );
    }

    @Override
    public User fromRow(String row) {
        List<String> fields = CsvFormat.decode(row);

        if (fields.size() != 7) {
            throw new IllegalArgumentException(
                    "Expected 7 user fields, got " + fields.size()
            );
        }

        return new User(
                fields.get(0),
                fields.get(1),
                fields.get(2),
                Role.valueOf(fields.get(3)),
                fields.get(4),
                fields.get(5),
                parseBoolean(fields.get(6))
        );
    }

    private boolean parseBoolean(String value) {
        if (!"true".equalsIgnoreCase(value)
                && !"false".equalsIgnoreCase(value)) {
            throw new IllegalArgumentException(
                    "Invalid active value: " + value
            );
        }

        return Boolean.parseBoolean(value);
    }
}