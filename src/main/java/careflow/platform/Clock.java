package careflow.platform;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface Clock {

    LocalDateTime now();

    LocalDate today();
}