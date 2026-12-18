package careflow.platform;

// Delivers events synchronously to registered listeners.

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {

    private final Map<Class<?>, CopyOnWriteArrayList<Consumer<Object>>>
            subscribers = new ConcurrentHashMap<>();

    @SuppressWarnings("unchecked")
    public <E> void subscribe(
            Class<E> eventType,
            Consumer<E> listener) {

        if (eventType == null || listener == null) {
            throw new IllegalArgumentException(
                    "Event type and listener cannot be null"
            );
        }

        Consumer<Object> registeredListener =
                event -> listener.accept((E) event);

        subscribers.computeIfAbsent(
                eventType,
                key -> new CopyOnWriteArrayList<>()
        ).add(registeredListener);
    }

    public <E> void publish(E event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }

        List<Consumer<Object>> listeners =
                subscribers.get(event.getClass());

        if (listeners == null) {
            return;
        }

        for (Consumer<Object> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException exception) {
                // One failing listener must not prevent other listeners.
                exception.printStackTrace();
            }
        }
    }

    public void clear() {
        subscribers.clear();
    }
}