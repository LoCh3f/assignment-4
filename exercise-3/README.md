# Exercise 3 · Distributed Critical Sections

Run with JDK 21, Gradle and RabbitMQ. To start a local broker with Docker, use

```sh
docker run --rm --name exercise-3-rabbitmq -p 127.0.0.1:5672:5672 rabbitmq:4.2
```

From `exercise-3`, build the launcher with `gradle installDist`. Start the coordinator in a separate terminal and wait for `Coordinator ready.`

```sh
build/install/critical-sections/bin/critical-sections coordinator
```

Run these commands in three worker terminals. Each worker prints when it requests, enters and exits the section. The `ENTER` and `EXIT` pairs for `shared` run one at a time.

```sh
build/install/critical-sections/bin/critical-sections worker shared A 3000
build/install/critical-sections/bin/critical-sections worker shared B 3000
build/install/critical-sections/bin/critical-sections worker shared C 3000
```

The worker arguments are the section name, a label for its log, and the time spent in the section in milliseconds. Use a different section name to run a worker independently. Add `--fail` after the duration to throw from the action and observe the next waiting worker proceed. Set `AMQP_URI` in every process to use a different broker address or account. The default is `amqp://guest:guest@127.0.0.1:5672`.

## Use the library

```java
try (var locks = CriticalSections.open()) {
    locks.withLock("shared", () -> {
        // Work that should run once at a time across processes.
    });
}
```

Use `criticalsections.CriticalSections` from the worker process. Each instance runs one action at a time. Waiting requests are granted in the order the coordinator receives them for that section.

The coordinator keeps grants in memory. A crashed holder can leave its section waiting indefinitely, while other sections remain available. Stop the old workers before starting a fresh coordinator after a failure.
