import java.util.concurrent.ThreadLocalRandom;

/**
 * Производитель: бесконечно создаёт партии по F случайных гласных и кладёт их на склад.
 * Останавливается, когда пул потоков прерывает его (shutdownNow).
 */
public class Producer implements Runnable {
    private static final String ГЛАСНЫЕ = "АЕЁИОУЫЭЮЯ";
    private static final int МИН_ПАУЗА_МС = 200;
    private static final int МАКС_ПАУЗА_МС = 700;

    private final Store склад;
    private final String имя;
    private final int размерПартии;
    private final Main окно;

    public Producer(Store склад, String имя, int размерПартии, Main окно) {
        this.склад = склад;
        this.имя = имя;
        this.размерПартии = размерПартии;
        this.окно = окно;
    }

    /** Создаёт партию из F случайных гласных. */
    private char[] создатьПартию() {
        ThreadLocalRandom случай = ThreadLocalRandom.current();
        char[] партия = new char[размерПартии];
        for (int i = 0; i < партия.length; i++) {
            партия[i] = ГЛАСНЫЕ.charAt(случай.nextInt(ГЛАСНЫЕ.length()));
        }
        return партия;
    }

    @Override
    public void run() {
        окно.журнал(имя + " начал работу (поток " + Thread.currentThread().getName() + ")");
        try {
            while (!Thread.currentThread().isInterrupted()) {
                склад.положить(имя, создатьПартию());
                Thread.sleep(ThreadLocalRandom.current().nextInt(МИН_ПАУЗА_МС, МАКС_ПАУЗА_МС));
            }
        } catch (InterruptedException прерывание) {
            // нормальная остановка: потребители насытились, пул прервал поток
        }
        окно.журнал(имя + " остановлен");
    }
}
