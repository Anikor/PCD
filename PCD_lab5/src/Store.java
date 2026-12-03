import java.util.ArrayList;
import java.util.LinkedList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Store {
    private final LinkedList<Character> items = new LinkedList<>();
    private final int capacity;
    private final Main window;

    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition notFull = lock.newCondition();
    private final Condition notEmpty = lock.newCondition();

    public Store(int capacity, Main window) {
        this.capacity = capacity;
        this.window = window;
    }

    public synchronized void put(String producer, char[] batch) throws InterruptedException {
        for (char vowel : batch) {
            while (items.size() >= capacity) {
                window.log("[ПОЛОН] Склад полон — " + producer + " ждёт");
                wait();
            }
            items.addLast(vowel);
            window.log(producer + " положил: " + vowel + " | " + items);
            window.updateStore(new ArrayList<>(items));
            notifyAll();
        }
    }

    public synchronized char take(String consumer) throws InterruptedException {
        while (items.isEmpty()) {
            window.log("[ПУСТ] Склад пуст — " + consumer + " ждёт");
            wait();
        }
        char vowel = items.removeFirst();
        window.log(consumer + " взял: " + vowel + " | " + items);
        window.updateStore(new ArrayList<>(items));
        notifyAll();
        return vowel;
    }
}
