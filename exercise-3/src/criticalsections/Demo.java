package criticalsections;

public final class Demo {
    private Demo() {}

    public static void main(String[] args) {
        try {
            if (args.length == 1 && args[0].equals("coordinator")) {
                Coordinator.run();
            } else if (args.length >= 4 && args.length <= 5 && args[0].equals("worker")
                    && (args.length == 4 || args[4].equals("--fail"))) {
                worker(args[1], args[2], Long.parseLong(args[3]), args.length == 5);
            } else {
                throw new IllegalArgumentException("Usage: coordinator | worker <section> <label> <milliseconds> [--fail]");
            }
        } catch (Exception error) {
            Throwable detail = error;
            while (detail.getMessage() == null && detail.getCause() != null) {
                detail = detail.getCause();
            }
            System.err.println(detail.getMessage() == null ? detail.getClass().getSimpleName() : detail.getMessage());
            System.exit(1);
        }
    }

    private static void worker(String section, String label, long milliseconds, boolean fail) throws Exception {
        if (milliseconds < 0) {
            throw new IllegalArgumentException("Milliseconds must be zero or more.");
        }
        try (CriticalSections locks = CriticalSections.open()) {
            System.out.printf("REQUEST %s %s%n", label, section);
            locks.withLock(section, () -> {
                System.out.printf("ENTER %s %s%n", label, section);
                try {
                    Thread.sleep(milliseconds);
                    if (fail) {
                        throw new IllegalStateException("Worker action failed.");
                    }
                } finally {
                    System.out.printf("EXIT %s %s%n", label, section);
                }
            });
        }
    }
}
