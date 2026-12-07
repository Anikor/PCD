import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Store {
    private final int capacity;
    private final int target;
    private final Deque<Integer> items = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();
    private final AtomicInteger claimed = new AtomicInteger();
    private final AtomicInteger producedCount = new AtomicInteger();
    private final AtomicInteger consumedCount = new AtomicInteger();
    private final AtomicLong producedSum = new AtomicLong();
    private final AtomicLong consumedSum = new AtomicLong();
    private final Map<String, AtomicInteger> takenBy = new ConcurrentHashMap<>();
    private final Object pauseMonitor = new Object();
    private boolean paused = false;

    public Store(int capacity, int target) {
        this.capacity = capacity;
        this.target = target;
    }

    public boolean claim() {
        return claimed.getAndUpdate(v -> v < target ? v + 1 : v) < target;
    }

    public void put(String name, int value) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            if (items.size() == capacity) {
                Main.log("Склад полон. " + name + " ждёт");
            }
            while (items.size() == capacity) {
                notFull.await();
            }
            items.addLast(value);
            producedSum.addAndGet(value);
            int total = producedCount.incrementAndGet();
            Main.log(name + " положил " + value + " | на складе " + items.size() + "/" + capacity + " | произведено всего: " + total);
            Main.showStock(items.size(), capacity, total, consumedCount.get());
            notEmpty.signal();
        } finally {
            lock.unlock();
        }
    }

    public int take(String name) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            if (items.isEmpty()) {
                Main.log("Склад пуст. " + name + " ждёт");
            }
            while (items.isEmpty()) {
                notEmpty.await();
            }
            int value = items.removeFirst();
            consumedSum.addAndGet(value);
            int total = consumedCount.incrementAndGet();
            takenBy.computeIfAbsent(name, k -> new AtomicInteger()).incrementAndGet();
            Main.log(name + " взял " + value + " | на складе " + items.size() + "/" + capacity + " | потреблено всего: " + total);
            Main.showStock(items.size(), capacity, producedCount.get(), total);
            notFull.signal();
            return value;
        } finally {
            lock.unlock();
        }
    }

    public void setPaused(boolean value) {
        synchronized (pauseMonitor) {
            paused = value;
            pauseMonitor.notifyAll();
        }
    }

    public void waitIfPaused(String name) throws InterruptedException {
        synchronized (pauseMonitor) {
            if (paused) {
                Main.log(name + " стоит на паузе");
            }
            while (paused) {
                pauseMonitor.wait();
            }
        }
    }

    public int getProducedCount() {
        return producedCount.get();
    }

    public int getConsumedCount() {
        return consumedCount.get();
    }

    public long getProducedSum() {
        return producedSum.get();
    }

    public long getConsumedSum() {
        return consumedSum.get();
    }

    public int getTakenBy(String name) {
        AtomicInteger count = takenBy.get(name);
        return count == null ? 0 : count.get();
    }

    public int size() {
        lock.lock();
        try {
            return items.size();
        } finally {
            lock.unlock();
        }
    }
}
