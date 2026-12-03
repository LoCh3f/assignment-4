package criticalsections;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.Delivery;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

final class Coordinator {
    private record Request(String id, String replyQueue) {}

    private static final class Section {
        Request active;
        final Deque<Request> waiting = new ArrayDeque<>();
    }

    private final Map<String, Section> sections = new HashMap<>();
    private final Broker.Publisher publisher;

    private Coordinator(Broker.Publisher publisher) {
        this.publisher = publisher;
    }

    static void run() throws Exception {
        try (Connection connection = Broker.connect(); Channel channel = connection.createChannel()) {
            channel.queueDeclare(Broker.REQUESTS, false, true, true, null);
            channel.basicQos(1);
            Coordinator coordinator = new Coordinator(new Broker.Publisher(channel));
            CompletableFuture<Void> stopped = new CompletableFuture<>();

            channel.addShutdownListener(stopped::completeExceptionally);
            channel.basicConsume(Broker.REQUESTS, false, (tag, delivery) -> {
                try {
                    coordinator.handle(delivery);
                    channel.basicAck(delivery.getEnvelope().getDeliveryTag(), false);
                } catch (Exception error) {
                    stopped.completeExceptionally(error);
                }
            }, tag -> stopped.completeExceptionally(new IOException("The request queue was cancelled.")));

            System.out.println("Coordinator ready.");
            stopped.get();
        }
    }

    private void handle(Delivery delivery) throws IOException {
        var properties = delivery.getProperties();
        String type = properties.getType();
        String id = properties.getCorrelationId();
        String replyQueue = properties.getReplyTo();
        String name = new String(delivery.getBody(), StandardCharsets.UTF_8);
        if (type == null || id == null || replyQueue == null || name.isBlank()) {
            return;
        }

        Request request = new Request(id, replyQueue);
        switch (type) {
            case Broker.ACQUIRE -> {
                Section section = sections.computeIfAbsent(name, ignored -> new Section());
                if (!request.equals(section.active) && !section.waiting.contains(request)) {
                    section.waiting.addLast(request);
                    grantNext(name, section);
                }
            }
            case Broker.RELEASE -> {
                Section section = sections.get(name);
                if (section != null && request.equals(section.active)) {
                    section.active = null;
                    grantNext(name, section);
                }
            }
            default -> { }
        }
    }

    private void grantNext(String name, Section section) throws IOException {
        while (section.active == null && !section.waiting.isEmpty()) {
            Request next = section.waiting.removeFirst();
            if (publisher.send(next.replyQueue(), Broker.GRANT, next.id(), null, name)) {
                section.active = next;
            }
        }
        if (section.active == null) {
            sections.remove(name);
        }
    }
}
