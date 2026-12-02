package Labs.Labs;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import java.awt.*;
public class Lab5 {
    static final int X = 4;   // producatori
    static final int Y = 3;   // consumatori
    static final int Z = 3;   // obiecte pentru fiecare consumator
    static final int D = 10;  // capacitatea depozitului
    static final int F = 2;
    static BlockingQueue<Character> depozit = new ArrayBlockingQueue<>(D);

    // ===== INTERFATA =====
    static JTextArea jurnal;

    static void creeazaFereastra() {
        JFrame f = new JFrame("Lab5 - Producator / Consumator");

        jurnal = new JTextArea();
        jurnal.setEditable(false);
        jurnal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        f.add(new JScrollPane(jurnal));
        f.setSize(650, 500);
        f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setVisible(true);
    }

    // Вызывается из любых потоков; окно меняется только в потоке Swing
    static void log(String mesaj) {
        SwingUtilities.invokeLater(() -> {
            jurnal.append(mesaj + "\n");
            jurnal.setCaretPosition(jurnal.getDocument().getLength());
        });
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(Lab5::creeazaFereastra);

        ExecutorService pool = Executors.newFixedThreadPool(X + Y); // 7 потоков

        for (int i = 1; i <= X; i++) pool.execute(new Producator(i));
        for (int i = 1; i <= Y; i++) pool.execute(new Consumator(i));

        pool.shutdown();                              // новых задач не принимаем
        pool.awaitTermination(60, TimeUnit.SECONDS);  // ждём, пока все задачи закончат

        log("Gata: produse " + Producator.TOTAL
                + ", consumate " + (Y * Z) + ", in depozit au ramas " + depozit.size());
    }

    // ===== CONSUMATOR =====
    static class Consumator implements Runnable {
        private final int id;

        Consumator(int id) {
            this.id = id;
        }

        @Override
        public void run() {
            int luate = 0; // сколько взял именно этот потребитель
            try {
                while (luate < Z) {
                    if (depozit.isEmpty()) {
                        log("Consumator-" + id + ": depozitul e gol, asteapta...");
                    }
                    char c = depozit.take(); // ждёт, пока в складе что-то появится
                    luate++;
                    log("Consumator-" + id + " a consumat " + c
                            + " (" + luate + "/" + Z + ") | in depozit: " + depozit.size());
                    Thread.sleep(300);
                }
                log("Consumator-" + id + " este satul: a luat " + Z + " obiecte");
            } catch (InterruptedException e) {
                return;
            }
        }
    }
    // ===== PRODUCATOR =====
    static class Producator implements Runnable {
        static final int TOTAL = (Y * Z + F - 1) / F * F; // 9, округлённое вверх до кратного F = 10
        static final AtomicInteger rezervate = new AtomicInteger(0);
        static final char[] VOCALE = {'A', 'E', 'I', 'O', 'U'};

        private final int id;

        Producator(int id) {
            this.id = id;
        }

        @Override
        public void run() {
            try {
                while (rezervate.getAndAdd(F) < TOTAL) { // резервируем F объектов из общего числа
                    for (int k = 0; k < F; k++) {        // производим F = 2 гласные
                        char c = VOCALE[(int) (Math.random() * VOCALE.length)];
                        if (depozit.remainingCapacity() == 0) {
                            log("Producator-" + id + ": depozitul e plin, asteapta...");
                        }
                        depozit.put(c); // если склад полный, ждёт свободного места
                        log("Producator-" + id + " a produs " + c
                                + " | in depozit: " + depozit.size() + "/" + D);
                        if (depozit.size() == D) {
                            log("  Depozitul e plin");
                        }
                    }
                    Thread.sleep((int) (Math.random() * 100));
                }
            } catch (InterruptedException e) {
                return;
            }
        }
    }
}