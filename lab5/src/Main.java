import java.util.concurrent.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static final int BUFFER_CAPACITY = 12;
    static final BlockingQueue<Integer> buffer = new ArrayBlockingQueue<>(BUFFER_CAPACITY);
    static final int CONSUMER_GOAL = 3;
    static final int PRODUCER_COUNT = 2;
    static final int CONSUMER_COUNT = 5;
    static final int TOTAL_OBJECTS = CONSUMER_GOAL * CONSUMER_COUNT;

    static final AtomicInteger totalProduced = new AtomicInteger(0);
    static final AtomicInteger totalConsumed = new AtomicInteger(0);
    static final Map<Integer, AtomicInteger> consumerCounters = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        ExecutorService executor = Executors.newFixedThreadPool(PRODUCER_COUNT + CONSUMER_COUNT);

        for (int i = 1; i <= CONSUMER_COUNT; i++) {
            consumerCounters.put(i, new AtomicInteger(0));
        }

        for (int i = 1; i <= PRODUCER_COUNT; i++) {
            executor.execute(new Producer(i));
        }

        for (int i = 1; i <= CONSUMER_COUNT; i++) {
            executor.execute(new Consumer(i));
        }

        executor.shutdown();
        try {
            executor.awaitTermination(60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("\n========== ИТОГОВЫЙ ОТЧЕТ ==========");
        System.out.println("Общее количество произведенных продуктов: " + totalProduced.get());
        System.out.println("Всего потреблено: " + totalConsumed.get());
        consumerCounters.forEach((id, count) ->
                System.out.println("Потребитель " + id + ": " + count.get() + " объектов потреблено"));
    }
}
