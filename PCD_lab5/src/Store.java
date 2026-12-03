import java.util.ArrayList;
import java.util.LinkedList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Store {
    private final LinkedList<Character> items = new LinkedList<>();
    private final int capacity;
    private final Main window;

    // true = "честный" замок: потоки получают его в порядке очереди
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();

    public Store(int capacity, Main window) {
        this.capacity = capacity;
        this.window = window;
    }

    public void put(String producer, char[] batch) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            for (char vowel : batch) {
                boolean warned = false;
                while (items.size() >= capacity) {
                    if (!warned) {
                        window.log("[ПОЛОН] Склад полон — " + producer + " ждёт");
                        warned = true;
                    }
                    notFull.await();
                }
                items.addLast(vowel);
                window.log(producer + " положил: " + vowel
                        + "   | на складе " + items.size() + "/" + capacity + ": " + items);
                window.updateStore(new ArrayList<>(items));
                notEmpty.signalAll();
            }
        } finally {
            lock.unlock();
        }
    }

    public char take(String consumer) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            boolean warned = false;
            while (items.isEmpty()) {
                if (!warned) {
                    window.log("[ПУСТ] Склад пуст — " + consumer + " ждёт");
                    warned = true;
                }
                notEmpty.await();
            }
            char vowel = items.removeFirst();
            window.log(consumer + " взял: " + vowel
                    + "   | на складе " + items.size() + "/" + capacity + ": " + items);
            window.updateStore(new ArrayList<>(items));
            notFull.signalAll();
            return vowel;
        } finally {
            lock.unlock();
        }
    }
}
