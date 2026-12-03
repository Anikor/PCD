import java.util.ArrayList;
import java.util.LinkedList;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Склад (общий буфер) вместимостью D.
 * Синхронизация: ReentrantLock + два условия (Condition):
 *   естьМесто   — ждут производители, когда склад полон;
 *   естьОбъекты — ждут потребители, когда склад пуст.
 */
public class Store {
    private final LinkedList<Character> объекты = new LinkedList<>();
    private final int вместимость;
    private final Main окно;

    // true = "честный" замок: потоки получают его в порядке очереди
    private final ReentrantLock замок = new ReentrantLock(true);
    private final Condition естьМесто = замок.newCondition();
    private final Condition естьОбъекты = замок.newCondition();

    public Store(int вместимость, Main окно) {
        this.вместимость = вместимость;
        this.окно = окно;
    }

    /**
     * Производитель кладёт партию гласных.
     * Объекты кладутся по одному: если склад заполнился посреди партии,
     * производитель ждёт, пока освободится место (склад никогда не переполняется).
     */
    public void положить(String производитель, char[] партия) throws InterruptedException {
        замок.lockInterruptibly();
        try {
            for (char гласная : партия) {
                boolean предупреждён = false;
                while (объекты.size() >= вместимость) {
                    if (!предупреждён) {
                        окно.журнал("[ПОЛОН] Склад полон — " + производитель + " ждёт");
                        предупреждён = true;
                    }
                    естьМесто.await(); // отпускает замок и ждёт сигнала
                }
                объекты.addLast(гласная);
                окно.журнал(производитель + " положил: " + гласная
                        + "   | на складе " + объекты.size() + "/" + вместимость + ": " + объекты);
                окно.обновитьСклад(new ArrayList<>(объекты));
                естьОбъекты.signalAll(); // будим ждущих потребителей
            }
        } finally {
            замок.unlock();
        }
    }

    /** Потребитель забирает одну гласную (самую старую). Если склад пуст — ждёт. */
    public char взять(String потребитель) throws InterruptedException {
        замок.lockInterruptibly();
        try {
            boolean предупреждён = false;
            while (объекты.isEmpty()) {
                if (!предупреждён) {
                    окно.журнал("[ПУСТ] Склад пуст — " + потребитель + " ждёт");
                    предупреждён = true;
                }
                естьОбъекты.await();
            }
            char гласная = объекты.removeFirst();
            окно.журнал(потребитель + " взял: " + гласная
                    + "   | на складе " + объекты.size() + "/" + вместимость + ": " + объекты);
            окно.обновитьСклад(new ArrayList<>(объекты));
            естьМесто.signalAll(); // будим ждущих производителей
            return гласная;
        } finally {
            замок.unlock();
        }
    }
}
