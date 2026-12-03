package criticalsections;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;

import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public final class CriticalSections implements Closeable {
    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private record Request(String section, String id, CompletableFuture<Void> granted) {}

    private final Connection connection;
    private final String replies;
    private final Broker.Publisher publisher;
    private volatile Request pending;
    private volatile Throwable unavailable;

    private CriticalSections(Connection connection) throws IOException {
        this.connection = connection;
        Channel channel = connection.createChannel();
        replies = channel.queueDeclare().getQueue();
        publisher = new Broker.Publisher(channel);
        channel.addShutdownListener(this::fail);
        channel.basicConsume(replies, true, (tag, delivery) -> {
            Request request = pending;
            var properties = delivery.getProperties();
            if (request != null && Broker.GRANT.equals(properties.getType())
                    && request.id().equals(properties.getCorrelationId())
                    && request.section().equals(new String(delivery.getBody(), StandardCharsets.UTF_8))) {
                request.granted().complete(null);
            }
        }, tag -> fail(new IOException("The reply queue was cancelled.")));
    }

    public static CriticalSections open() throws Exception {
        Connection connection = Broker.connect();
        try {
            return new CriticalSections(connection);
        } catch (Exception error) {
            connection.abort();
            throw error;
        }
    }

    /** Waits for the named section and runs one action at a time on this client. */
    public synchronized void withLock(String section, Action action) throws Exception {
        if (section == null || section.isBlank()) {
            throw new IllegalArgumentException("Enter a section name.");
        }
        Objects.requireNonNull(action, "action");
        if (pending != null) {
            throw new IllegalStateException("A critical section is already active on this client.");
        }

        Request request = new Request(section, UUID.randomUUID().toString(), new CompletableFuture<>());
        pending = request;
        try {
            if (unavailable != null) {
                throw new IOException("The RabbitMQ client is unavailable.", unavailable);
            }
            send(Broker.ACQUIRE, request);
            try {
                request.granted().join();
            } catch (CompletionException error) {
                throw new IOException("The connection closed while waiting for a grant.", error.getCause());
            }

            Throwable failure = null;
            try {
                action.run();
            } catch (Exception | Error error) {
                failure = error;
                throw error;
            } finally {
                try {
                    send(Broker.RELEASE, request);
                } catch (IOException | RuntimeException error) {
                    if (failure == null) {
                        throw error;
                    }
                    failure.addSuppressed(error);
                }
            }
        } finally {
            pending = null;
        }
    }

    private void send(String type, Request request) throws IOException {
        if (!publisher.send(Broker.REQUESTS, type, request.id(), replies, request.section())) {
            throw new IOException("No coordinator received the " + type + " message.");
        }
    }

    private void fail(Throwable error) {
        unavailable = error;
        Request request = pending;
        if (request != null) {
            request.granted().completeExceptionally(error);
        }
    }

    @Override
    public synchronized void close() throws IOException {
        connection.close();
    }
}
