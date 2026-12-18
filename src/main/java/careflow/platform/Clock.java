/*
 * Clock.java - time source abstraction for services and UI.
 * Real code uses SystemClock; tests can inject a fixed clock through now()/today().
 */
package careflow.platform;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface Clock {

    LocalDateTime now();

    LocalDate today();
}