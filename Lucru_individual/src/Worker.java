import java.util.concurrent.Phaser;
import java.util.concurrent.ThreadLocalRandom;

public class Worker extends Thread {
    public enum Role {
        PRODUCER,
        CONSUMER
    }

    private final Store store;
    private final Role role;
    private final int quota;
    private final Phaser phaser;
    private volatile long pairSum;
    private volatile int handled;

    public Worker(ThreadGroup group, String name, Store store, Role role, int quota, Phaser phaser) {
        super(group, name);
        this.store = store;
        this.role = role;
        this.quota = quota;
        this.phaser = phaser;
        phaser.register();
    }

    @Override
    public void run() {
        try {
            phaser.arriveAndAwaitAdvance();
            if (role == Role.PRODUCER) {
                produce();
            } else {
                consume();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            phaser.arriveAndDeregister();
        }
        Main.log(getName() + " завершил работу, обработано: " + handled);
    }

    private void produce() throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        while (store.claim()) {
            store.waitIfPaused(getName());
            int value = (random.nextInt(50) + 1) * 2;
            store.put(getName(), value);
            handled++;
            Thread.sleep(random.nextInt(60));
        }
    }

    private void consume() throws InterruptedException {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int previous = -1;
        for (int i = 0; i < quota; i++) {
            store.waitIfPaused(getName());
            int value = store.take(getName());
            handled++;
            if (previous == -1) {
                previous = value;
            } else {
                long product = (long) previous * value;
                pairSum += product;
                Main.log(getName() + " | пара: " + previous + " * " + value + " = " + product);
                previous = -1;
            }
            Thread.sleep(random.nextInt(120));
        }
        if (previous != -1) {
            Main.log(getName() + " | число " + previous + " осталось без пары");
        }
    }

    public long getPairSum() {
        return pairSum;
    }

    public int getHandled() {
        return handled;
    }

    public Role getRole() {
        return role;
    }
}
