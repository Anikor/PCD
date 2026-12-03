import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Вариант 7: производители создают гласные, потребители их забирают.
 * Графический интерфейс + запуск потоков в пуле (ExecutorService).
 */
public class Main extends JFrame {
    // --- параметры варианта 7 ---
    static final int X = 3;  // количество производителей
    static final int Y = 3;  // количество потребителей
    static final int Z = 5;  // сколько гласных нужно каждому потребителю
    static final int D = 6;  // вместимость склада
    static final int F = 2;  // сколько гласных производитель создаёт за раз

    private static final DateTimeFormatter ФОРМАТ_ВРЕМЕНИ = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    // --- элементы окна ---
    private final JButton кнопкаСтарт = new JButton("Старт");
    private final JButton кнопкаСтоп = new JButton("Стоп");
    private final JTextArea полеЖурнала = new JTextArea();
    private final JProgressBar заполненностьСклада = new JProgressBar(0, D);
    private final JLabel содержимоеСклада = new JLabel("[]");
    private final JProgressBar[] полосыПотребителей = new JProgressBar[Y];

    // поток, который управляет запуском (нужен, чтобы кнопка "Стоп" могла его прервать)
    private volatile Thread координатор;

    public Main() {
        super("Вариант 7: X=" + X + ", Y=" + Y + ", Z=" + Z + ", D=" + D + ", F=" + F + " — гласные");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);

        // верхняя панель с кнопками
        JPanel верх = new JPanel(new FlowLayout(FlowLayout.LEFT));
        верх.add(кнопкаСтарт);
        верх.add(кнопкаСтоп);
        кнопкаСтоп.setEnabled(false);

        // журнал событий
        полеЖурнала.setEditable(false);
        полеЖурнала.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane прокрутка = new JScrollPane(полеЖурнала);
        прокрутка.setBorder(BorderFactory.createTitledBorder("Журнал событий"));

        // панель склада
        JPanel панельСклада = new JPanel(new BorderLayout(5, 5));
        панельСклада.setBorder(BorderFactory.createTitledBorder("Склад"));
        заполненностьСклада.setStringPainted(true);
        панельСклада.add(заполненностьСклада, BorderLayout.NORTH);
        панельСклада.add(содержимоеСклада, BorderLayout.CENTER);

        // панель потребителей: по полосе прогресса на каждого
        JPanel панельПотребителей = new JPanel();
        панельПотребителей.setLayout(new BoxLayout(панельПотребителей, BoxLayout.Y_AXIS));
        панельПотребителей.setBorder(BorderFactory.createTitledBorder("Потребители"));
        for (int i = 0; i < Y; i++) {
            полосыПотребителей[i] = new JProgressBar(0, Z);
            полосыПотребителей[i].setStringPainted(true);
            панельПотребителей.add(полосыПотребителей[i]);
            панельПотребителей.add(Box.createVerticalStrut(5));
        }

        JPanel справа = new JPanel(new BorderLayout(5, 5));
        справа.setPreferredSize(new Dimension(320, 0));
        справа.add(панельСклада, BorderLayout.NORTH);
        справа.add(панельПотребителей, BorderLayout.CENTER);

        add(верх, BorderLayout.NORTH);
        add(прокрутка, BorderLayout.CENTER);
        add(справа, BorderLayout.EAST);

        сброситьИндикаторы();
        кнопкаСтарт.addActionListener(e -> запустить());
        кнопкаСтоп.addActionListener(e -> остановить());
    }

    private void сброситьИндикаторы() {
        обновитьСклад(Collections.<Character>emptyList());
        for (int i = 1; i <= Y; i++) обновитьПотребителя(i, 0);
    }

    /** Кнопка "Старт": очищаем окно и запускаем координатор в отдельном потоке. */
    private void запустить() {
        полеЖурнала.setText("");
        сброситьИндикаторы();
        переключитьКнопки(true);
        // координатор ждёт потребителей — в потоке интерфейса (EDT) этого делать нельзя, окно зависнет
        координатор = new Thread(this::выполнить, "Координатор");
        координатор.start();
    }

    /** Кнопка "Стоп": прерываем координатор, он сам остановит пул. */
    private void остановить() {
        Thread к = координатор;
        if (к != null) к.interrupt();
    }

    /** Основная логика: создать склад и пул, запустить всех и дождаться потребителей. */
    private void выполнить() {
        журнал("=== Старт: " + X + " производителя, " + Y + " потребителя, склад на " + D + " мест ===");
        Store склад = new Store(D, this);
        CountDownLatch всеНасытились = new CountDownLatch(Y);

        // пул фиксированного размера: ровно X + Y потоков, по одному на каждого участника
        ExecutorService пул = Executors.newFixedThreadPool(X + Y);

        for (int i = 1; i <= X; i++) {
            пул.execute(new Producer(склад, "Производитель №" + i, F, this));
        }
        for (int i = 1; i <= Y; i++) {
            пул.execute(new Consumer(склад, i, Z, всеНасытились, this));
        }

        boolean остановленоВручную = false;
        try {
            всеНасытились.await(); // ждём, пока каждый потребитель получит Z гласных
        } catch (InterruptedException e) {
            остановленоВручную = true;
        }

        // производители работают бесконечно, поэтому shutdownNow() прерывает (interrupt) все потоки пула
        пул.shutdownNow();
        try {
            if (!пул.awaitTermination(3, TimeUnit.SECONDS)) {
                журнал("Не все потоки успели завершиться");
            }
        } catch (InterruptedException ignored) {
        }

        журнал(остановленоВручную
                ? "=== Работа остановлена пользователем ==="
                : "=== Все потребители удовлетворены, работа окончена ===");
        SwingUtilities.invokeLater(() -> переключитьКнопки(false));
    }

    private void переключитьКнопки(boolean идётРабота) {
        кнопкаСтарт.setEnabled(!идётРабота);
        кнопкаСтоп.setEnabled(идётРабота);
    }

    // ---------- методы для потоков (менять Swing можно только из EDT, поэтому invokeLater) ----------

    /** Добавить строку в журнал (и в консоль). */
    public void журнал(String сообщение) {
        String строка = LocalTime.now().format(ФОРМАТ_ВРЕМЕНИ) + "  " + сообщение;
        System.out.println(строка);
        SwingUtilities.invokeLater(() -> {
            полеЖурнала.append(строка + "\n");
            полеЖурнала.setCaretPosition(полеЖурнала.getDocument().getLength());
        });
    }

    /** Показать текущее содержимое склада. */
    public void обновитьСклад(List<Character> содержимое) {
        SwingUtilities.invokeLater(() -> {
            заполненностьСклада.setValue(содержимое.size());
            String состояние = содержимое.isEmpty() ? " (ПУСТ)"
                    : содержимое.size() >= D ? " (ПОЛОН)" : "";
            заполненностьСклада.setString(содержимое.size() + " / " + D + состояние);
            содержимоеСклада.setText(содержимое.toString());
        });
    }

    /** Показать, сколько гласных уже получил потребитель с данным номером (с 1). */
    public void обновитьПотребителя(int номер, int получено) {
        SwingUtilities.invokeLater(() -> {
            JProgressBar полоса = полосыПотребителей[номер - 1];
            полоса.setValue(получено);
            полоса.setString("Потребитель №" + номер + ": " + получено + " / " + Z);
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
