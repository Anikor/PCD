import java.util.concurrent.ThreadLocalRandom;

public class Producer implements Runnable {
    private static final String VOWELS = "АЕЁИОУЫЭЮЯ";
    private static final int MIN_PAUSE_MS = 200;
    private static final int MAX_PAUSE_MS = 700;

    private final Store store;
    private final String name;
    private final int batchSize;
    private final Main window;

    public Producer(Store store, String name, int batchSize, Main window) {
        this.store = store;
        this.name = name;
        this.batchSize = batchSize;
        this.window = window;
    }

    private char[] createBatch() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        char[] batch = new char[batchSize];
        for (int i = 0; i < batch.length; i++) {
            batch[i] = VOWELS.charAt(random.nextInt(VOWELS.length()));
        }
        return batch;
    }

    @Override
    public void run() {
        window.log(name + " начал работу (поток " + Thread.currentThread().getName() + ")");
        try {
            while (!Thread.currentThread().isInterrupted()) {
                store.put(name, createBatch());
                Thread.sleep(ThreadLocalRandom.current().nextInt(MIN_PAUSE_MS, MAX_PAUSE_MS));
            }
        } catch (InterruptedException interruption) {
        }
        window.log(name + " остановлен");
    }
}
