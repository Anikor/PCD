import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Потребитель: забирает со склада гласные, пока не получит Z штук.
 * По завершении уменьшает счётчик всеНасытились — так координатор узнаёт,
 * что все потребители удовлетворены.
 */
public class Consumer implements Runnable {
    private static final int МИН_ПАУЗА_МС = 300;
    private static final int МАКС_ПАУЗА_МС = 900;

    private final Store склад;
    private final String имя;
    private final int номер;
    private final int нужно;
    private final CountDownLatch всеНасытились;
    private final Main окно;

    public Consumer(Store склад, int номер, int нужно, CountDownLatch всеНасытились, Main окно) {
        this.склад = склад;
        this.номер = номер;
        this.имя = "Потребитель №" + номер;
        this.нужно = нужно;
        this.всеНасытились = всеНасытились;
        this.окно = окно;
    }

    @Override
    public void run() {
        окно.журнал(имя + " начал работу (поток " + Thread.currentThread().getName() + ")");
        StringBuilder полученные = new StringBuilder();
        try {
            for (int получено = 1; получено <= нужно; получено++) {
                полученные.append(склад.взять(имя)).append(' ');
                окно.обновитьПотребителя(номер, получено);
                Thread.sleep(ThreadLocalRandom.current().nextInt(МИН_ПАУЗА_МС, МАКС_ПАУЗА_МС));
            }
            окно.журнал(">>> " + имя + " получил все " + нужно + " гласных (" + полученные.toString().trim() + "), завершён");
        } catch (InterruptedException прерывание) {
            окно.журнал(имя + " прерван (работа остановлена)");
        } finally {
            всеНасытились.countDown();
        }
    }
}
