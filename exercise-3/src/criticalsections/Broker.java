package criticalsections;

import com.rabbitmq.client.AMQP.BasicProperties;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

final class Broker {
    static final String REQUESTS = "critical-sections.requests";
    static final String ACQUIRE = "acquire";
    static final String GRANT = "grant";
    static final String RELEASE = "release";

    private Broker() {}

    static Connection connect() throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setUri(System.getenv().getOrDefault("AMQP_URI", "amqp://guest:guest@127.0.0.1:5672"));
        factory.setAutomaticRecoveryEnabled(false);
        return factory.newConnection();
    }

    // Each publisher sends one message at a time on its channel.
    static final class Publisher {
        private final Channel channel;
        private final AtomicBoolean returned = new AtomicBoolean();
        private boolean ready = true;

        Publisher(Channel channel) throws IOException {
            this.channel = channel;
            channel.confirmSelect();
            channel.addReturnListener(reply -> returned.set(true));
        }

        boolean send(String queue, String type, String id, String replyTo, String section) throws IOException {
            if (!ready) {
                throw new IOException("A previous RabbitMQ publication has an unknown outcome.");
            }
            BasicProperties properties = new BasicProperties.Builder()
                    .type(type).correlationId(id).replyTo(replyTo).build();
            ready = false;
            returned.set(false);
            channel.basicPublish("", queue, true, properties, section.getBytes(StandardCharsets.UTF_8));
            try {
                channel.waitForConfirmsOrDie(5_000);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while waiting for RabbitMQ to confirm a message.", error);
            } catch (TimeoutException error) {
                throw new IOException("RabbitMQ did not confirm the message in time.", error);
            }
            // RabbitMQ returns an unroutable message before confirming it.
            ready = true;
            return !returned.get();
        }
    }
}
