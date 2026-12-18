package careflow.core.exception;

// Central application logger; sensitive information such as passwords must never be logged.

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class AppLogger {

    private static final Logger LOGGER =
            Logger.getLogger("careflow");

    private static boolean initialized;

    private AppLogger() {
    }

    public static synchronized void initialize(Path logDirectory) {
        if (initialized) {
            return;
        }

        try {
            Files.createDirectories(logDirectory);

            FileHandler handler = new FileHandler(
                    logDirectory.resolve("careflow-%g.log").toString(),
                    1_000_000,
                    3,
                    true
            );

            handler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(handler);
            LOGGER.setLevel(Level.INFO);

            initialized = true;

        } catch (IOException exception) {
            LOGGER.log(
                    Level.SEVERE,
                    "Could not initialize application logging",
                    exception
            );
        }
    }

    public static void info(String message) {
        LOGGER.info(message);
    }

    public static void warning(String message) {
        LOGGER.warning(message);
    }

    public static void error(String message, Throwable exception) {
        LOGGER.log(Level.SEVERE, message, exception);
    }
}