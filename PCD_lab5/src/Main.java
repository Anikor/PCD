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

public class Main extends JFrame {

    static final int X = 3;  //произв
    static final int Y = 3;  //потреб
    static final int Z = 5;  //гласных на потреб
    static final int D = 6;  //склад
    static final int F = 2;  //гласных произв за раз

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final JButton startButton = new JButton("Старт");
    private final JButton stopButton = new JButton("Стоп");
    private final JTextArea logArea = new JTextArea();
    private final JProgressBar storeFillBar = new JProgressBar(0, D);
    private final JLabel storeContentsLabel = new JLabel("[]");
    private final JProgressBar[] consumerBars = new JProgressBar[Y];

    private volatile Thread coordinator;

    public Main() {
        super("Вариант 7: X=" + X + ", Y=" + Y + ", Z=" + Z + ", D=" + D + ", F=" + F + " — гласные");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(startButton);
        topPanel.add(stopButton);
        stopButton.setEnabled(false);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("Журнал событий"));

        JPanel storePanel = new JPanel(new BorderLayout(5, 5));
        storePanel.setBorder(BorderFactory.createTitledBorder("Склад"));
        storeFillBar.setStringPainted(true);
        storePanel.add(storeFillBar, BorderLayout.NORTH);
        storePanel.add(storeContentsLabel, BorderLayout.CENTER);

        JPanel consumersPanel = new JPanel();
        consumersPanel.setLayout(new BoxLayout(consumersPanel, BoxLayout.Y_AXIS));
        consumersPanel.setBorder(BorderFactory.createTitledBorder("Потребители"));
        for (int i = 0; i < Y; i++) {
            consumerBars[i] = new JProgressBar(0, Z);
            consumerBars[i].setStringPainted(true);
            consumersPanel.add(consumerBars[i]);
            consumersPanel.add(Box.createVerticalStrut(5));
        }

        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(320, 0));
        rightPanel.add(storePanel, BorderLayout.NORTH);
        rightPanel.add(consumersPanel, BorderLayout.CENTER);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(rightPanel, BorderLayout.EAST);

        resetIndicators();
        startButton.addActionListener(e -> start());
        stopButton.addActionListener(e -> stop());
    }

    //--------------------------------------------------------------------------------------------------------

    private void resetIndicators() {
        updateStore(Collections.<Character>emptyList());
        for (int i = 1; i <= Y; i++) updateConsumer(i, 0);
    }

    private void start() {
        logArea.setText("");
        resetIndicators();
        toggleButtons(true);
        coordinator = new Thread(this::runSimulation, "Координатор");
        coordinator.start();
    }

    private void stop() {
        Thread c = coordinator;
        if (c != null) c.interrupt();
    }

    private void runSimulation() {
        log("=== Старт: " + X + " производителя, " + Y + " потребителя, склад на " + D + " мест ===");
        Store store = new Store(D, this);
        CountDownLatch allSatisfied = new CountDownLatch(Y);

        ExecutorService pool = Executors.newFixedThreadPool(X + Y);

        for (int i = 1; i <= X; i++) {
            pool.execute(new Producer(store, "Производитель №" + i, F, this));
        }
        for (int i = 1; i <= Y; i++) {
            pool.execute(new Consumer(store, i, Z, allSatisfied, this));
        }

        boolean stoppedManually = false;
        try {
            allSatisfied.await();
        } catch (InterruptedException e) {
            stoppedManually = true;
        }

        pool.shutdownNow();
        try {
            if (!pool.awaitTermination(3, TimeUnit.SECONDS)) {
                log("Не все потоки успели завершиться");
            }
        } catch (InterruptedException ignored) {
        }

        log(stoppedManually
                ? "=== Работа остановлена пользователем ==="
                : "=== Все потребители удовлетворены, работа окончена ===");
        SwingUtilities.invokeLater(() -> toggleButtons(false));
    }

    private void toggleButtons(boolean running) {
        startButton.setEnabled(!running);
        stopButton.setEnabled(running);
    }

    public void log(String message) {
        String line = LocalTime.now().format(TIME_FORMAT) + "  " + message;
        System.out.println(line);
        SwingUtilities.invokeLater(() -> {
            logArea.append(line + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public void updateStore(List<Character> contents) {
        SwingUtilities.invokeLater(() -> {
            storeFillBar.setValue(contents.size());
            String status = contents.isEmpty() ? " (ПУСТ)"
                    : contents.size() >= D ? " (ПОЛОН)" : "";
            storeFillBar.setString(contents.size() + " / " + D + status);
            storeContentsLabel.setText(contents.toString());
        });
    }

    public void updateConsumer(int number, int receivedCount) {
        SwingUtilities.invokeLater(() -> {
            JProgressBar bar = consumerBars[number - 1];
            bar.setValue(receivedCount);
            bar.setString("Потребитель №" + number + ": " + receivedCount + " / " + Z);
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
