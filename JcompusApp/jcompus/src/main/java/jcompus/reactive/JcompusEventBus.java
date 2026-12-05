package jcompus.reactive;

import java.util.concurrent.Flow;
import java.util.concurrent.SubmissionPublisher;

public final class JcompusEventBus implements AutoCloseable {

    private static volatile JcompusEventBus instance;
    private final SubmissionPublisher<JcompusEvent> publisher;

    private JcompusEventBus() {
        this.publisher = new SubmissionPublisher<>();
    }

    public static JcompusEventBus getInstance() {
        if (instance == null) {
            synchronized (JcompusEventBus.class) {
                if (instance == null) {
                    instance = new JcompusEventBus();
                }
            }
        }
        return instance;
    }

    public void publish(JcompusEvent event) {
        publisher.submit(event);
    }

    public void subscribe(Flow.Subscriber<? super JcompusEvent> subscriber) {
        publisher.subscribe(subscriber);
    }

    @Override
    public void close() {
        publisher.close();
    }
}