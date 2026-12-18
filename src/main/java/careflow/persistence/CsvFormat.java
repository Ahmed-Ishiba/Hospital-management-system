package careflow.persistence;

// Provides CSV field escaping and parsing for serializers.

import java.util.ArrayList;
import java.util.List;

public final class CsvFormat {

    private CsvFormat() {
    }

    public static String encode(String... fields) {
        List<String> encoded = new ArrayList<>();

        for (String field : fields) {
            String value = field == null ? "" : field;

            if (value.contains(",")
                    || value.contains("\"")
                    || value.contains("\n")
                    || value.contains("\r")) {

                value = "\"" + value.replace("\"", "\"\"") + "\"";
            }

            encoded.add(value);
        }

        return String.join(",", encoded);
    }

    public static List<String> decode(String row) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean insideQuotes = false;

        for (int index = 0; index < row.length(); index++) {
            char current = row.charAt(index);

            if (current == '"') {
                if (insideQuotes
                        && index + 1 < row.length()
                        && row.charAt(index + 1) == '"') {

                    field.append('"');
                    index++;

                } else {
                    insideQuotes = !insideQuotes;
                }

            } else if (current == ',' && !insideQuotes) {
                fields.add(field.toString());
                field.setLength(0);

            } else {
                field.append(current);
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "CSV row contains an unclosed quoted field"
            );
        }

        fields.add(field.toString());

        return fields;
    }
}