package careflow.platform;

// Provides the real system date and time to the application.

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SystemClock implements Clock {

    @Override
    public LocalDateTime now() {
        return LocalDateTime.now();
    }

    @Override
    public LocalDate today() {
        return LocalDate.now();
    }
}