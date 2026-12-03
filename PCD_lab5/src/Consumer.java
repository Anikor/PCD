import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

public class Consumer implements Runnable {
    private static final int MIN_PAUSE_MS = 300;
    private static final int MAX_PAUSE_MS = 900;

    private final Store store;
    private final String name;
    private final int number;
    private final int needed;
    private final CountDownLatch allSatisfied;
    private final Main window;

    public Consumer(Store store, int number, int needed, CountDownLatch allSatisfied, Main window) {
        this.store = store;
        this.number = number;
        this.name = "Потребитель №" + number;
        this.needed = needed;
        this.allSatisfied = allSatisfied;
        this.window = window;
    }

    @Override
    public void run() {
        window.log(name + " начал работу (поток " + Thread.currentThread().getName() + ")");
        StringBuilder received = new StringBuilder();
        try {
            for (int receivedCount = 1; receivedCount <= needed; receivedCount++) {
                received.append(store.take(name)).append(' ');
                window.updateConsumer(number, receivedCount);
                Thread.sleep(ThreadLocalRandom.current().nextInt(MIN_PAUSE_MS, MAX_PAUSE_MS));
            }
            window.log(">>> " + name + " получил все " + needed + " гласных (" + received.toString().trim() + "), завершён");
        } catch (InterruptedException interruption) {
            window.log(name + " прерван (работа остановлена)");
        } finally {
            allSatisfied.countDown();
        }
    }
}
