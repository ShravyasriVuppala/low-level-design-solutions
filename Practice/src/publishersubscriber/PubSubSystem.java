package publishersubscriber;
/*
    LLD question was to create a publisher subscriber kind of system
where a publisher can send events related to a particular event type
and all subscribers subscribed to that event type should receive that message.
Subscribers can subscribe and unsubscribe to a particular event type

    Requirements
    1. Subscriber can subscribe or unsubscribe for an eventType
    2. Publisher sends event to eventType
    3. Subscribers receive events from eventType it is subscribing to

    Entities

 */

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

interface Subscriber {
    void onEvent(Event event);
}

class EmailSubscriber implements Subscriber {
    public void onEvent(Event event) {
        // sendEmail(event.payload());
    }
}
record Event(String type, String payload) {}

class PubSubBroker {
    private final ConcurrentHashMap<String, Set<Subscriber>> subscribers =
            new ConcurrentHashMap<>();

    public void subscribe(String eventType, Subscriber subscriber) {
        subscribers.computeIfAbsent(eventType, key -> ConcurrentHashMap.newKeySet())
                .add(subscriber);
    }

    public void unsubscribe(String eventType, Subscriber subscriber) {
        Set<Subscriber> group = subscribers.get(eventType);
        if (group != null) group.remove(subscriber);
    }

    public void publish(Event event) {
        Set<Subscriber> group = subscribers.get(event.type());
        if (group == null) return;

        for (Subscriber subscriber : group) {
            subscriber.onEvent(event);
        }
    }
}
