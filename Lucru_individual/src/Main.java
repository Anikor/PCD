import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;
import java.util.concurrent.TimeUnit;

public class Main {
    static int producersCount = 2;
    static int consumersCount = 5;
    static int perConsumer = 4;
    static int capacity = 12;

    private static JTextArea textArea;
    private static JLabel stockLabel;
    private static JProgressBar stockBar;
    private static JButton startButton;
    private static JButton pauseButton;
    private static volatile Store currentStore;
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    public static void main(String[] args) throws InterruptedException {
        boolean console = GraphicsEnvironment.isHeadless();
        List<Integer> numbers = new ArrayList<>();
        for (String arg : args) {
            if (arg.equals("console") || arg.equals("-console")) {
                console = true;
            } else {
                try {
                    numbers.add(Integer.parseInt(arg));
                } catch (NumberFormatException e) {
                    System.out.println("Непонятный аргумент: " + arg);
                }
            }
        }
        if (numbers.size() > 0) producersCount = numbers.get(0);
        if (numbers.size() > 1) consumersCount = numbers.get(1);
        if (numbers.size() > 2) perConsumer = numbers.get(2);
        if (numbers.size() > 3) capacity = numbers.get(3);

        if (producersCount < 1 || consumersCount < 1 || perConsumer < 1 || capacity < 1) {
            System.out.println("Все параметры должны быть больше нуля");
            System.exit(1);
        }

        if (console) {
            executor.submit(() -> runSimulation(producersCount, consumersCount, perConsumer, capacity));
            executor.shutdown();
            executor.awaitTermination(5, TimeUnit.MINUTES);
        } else {
            SwingUtilities.invokeLater(Main::createWindow);
        }
    }

    private static void createWindow() {
        JFrame frame = new JFrame("Склад - индивидуальная работа PCD");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 600);
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());

        JPanel top = new JPanel(new GridLayout(2, 1));

        JPanel params = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField producersField = new JTextField(String.valueOf(producersCount), 3);
        JTextField consumersField = new JTextField(String.valueOf(consumersCount), 3);
        JTextField perConsumerField = new JTextField(String.valueOf(perConsumer), 3);
        JTextField capacityField = new JTextField(String.valueOf(capacity), 3);
        params.add(new JLabel("Производителей:"));
        params.add(producersField);
        params.add(new JLabel("Потребителей:"));
        params.add(consumersField);
        params.add(new JLabel("Чисел на потребителя:"));
        params.add(perConsumerField);
        params.add(new JLabel("Размер склада:"));
        params.add(capacityField);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        startButton = new JButton("Старт");
        pauseButton = new JButton("Пауза");
        JButton clearButton = new JButton("Очистить");
        pauseButton.setEnabled(false);
        stockLabel = new JLabel("Склад: 0/0   Произведено: 0   Потреблено: 0");
        stockBar = new JProgressBar(0, capacity);
        stockBar.setStringPainted(true);
        buttons.add(startButton);
        buttons.add(pauseButton);
        buttons.add(clearButton);
        buttons.add(stockBar);
        buttons.add(stockLabel);

        top.add(params);
        top.add(buttons);

        textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane scrollPane = new JScrollPane(textArea);

        frame.add(top, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);

        startButton.addActionListener(e -> {
            int p, c, q, cap;
            try {
                p = Integer.parseInt(producersField.getText().trim());
                c = Integer.parseInt(consumersField.getText().trim());
                q = Integer.parseInt(perConsumerField.getText().trim());
                cap = Integer.parseInt(capacityField.getText().trim());
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Введите целые числа!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (p < 1 || c < 1 || q < 1 || cap < 1) {
                JOptionPane.showMessageDialog(frame, "Все числа должны быть больше нуля!", "Ошибка", JOptionPane.ERROR_MESSAGE);
                return;
            }
            startButton.setEnabled(false);
            pauseButton.setEnabled(true);
            pauseButton.setText("Пауза");
            stockBar.setMaximum(cap);
            stockBar.setValue(0);
            executor.submit(() -> {
                runSimulation(p, c, q, cap);
                SwingUtilities.invokeLater(() -> {
                    startButton.setEnabled(true);
                    pauseButton.setEnabled(false);
                    pauseButton.setText("Пауза");
                });
                typeAuthor();
            });
        });

        pauseButton.addActionListener(e -> {
            Store store = currentStore;
            if (store == null) return;
            if (pauseButton.getText().equals("Пауза")) {
                store.setPaused(true);
                pauseButton.setText("Продолжить");
                log("---- ПАУЗА ----");
            } else {
                store.setPaused(false);
                pauseButton.setText("Пауза");
                log("---- ПРОДОЛЖАЕМ ----");
            }
        });

        clearButton.addActionListener(e -> textArea.setText(""));

        frame.setVisible(true);
        log("Задайте параметры и нажмите \"Старт\"");
    }

    static boolean runSimulation(int producersCount, int consumersCount, int perConsumer, int capacity) {
        int target = consumersCount * perConsumer;
        Store store = new Store(capacity, target);
        currentStore = store;
        Phaser phaser = new Phaser(1);

        log("========== НОВЫЙ ЗАПУСК ==========");
        log("Производителей: " + producersCount + ", потребителей: " + consumersCount
                + ", по " + perConsumer + " числа, склад на " + capacity + " мест, всего чисел: " + target);

        ThreadGroup producerGroup = new ThreadGroup("Производители");
        ThreadGroup consumerGroup = new ThreadGroup("Потребители");
        producerGroup.setMaxPriority(8);
        consumerGroup.setMaxPriority(6);

        List<Worker> producers = new ArrayList<>();
        List<Worker> consumers = new ArrayList<>();

        for (int i = 1; i <= producersCount; i++) {
            Worker producer = new Worker(producerGroup, "Производитель №" + i, store, Worker.Role.PRODUCER, 0, phaser);
            producer.setPriority(Math.min(Thread.MAX_PRIORITY, Thread.NORM_PRIORITY + i));
            producers.add(producer);
        }

        for (int i = 1; i <= consumersCount; i++) {
            Worker consumer = new Worker(consumerGroup, "Потребитель №" + i, store, Worker.Role.CONSUMER, perConsumer, phaser);
            consumer.setPriority(Math.min(Thread.MAX_PRIORITY, Thread.MIN_PRIORITY + i));
            consumers.add(consumer);
        }

        for (Worker consumer : consumers) {
            consumer.start();
        }
        for (Worker producer : producers) {
            producer.start();
        }

        log("Группа \"" + producerGroup.getName() + "\" (макс. приоритет " + producerGroup.getMaxPriority() + "):");
        for (Worker producer : producers) {
            log("   " + producer.getName() + ", приоритет " + producer.getPriority());
        }
        log("Группа \"" + consumerGroup.getName() + "\" (макс. приоритет " + consumerGroup.getMaxPriority() + "):");
        for (Worker consumer : consumers) {
            log("   " + consumer.getName() + ", приоритет " + consumer.getPriority());
        }
        log("Все потоки готовы, старт!");
        phaser.arriveAndDeregister();

        try {
            for (Worker producer : producers) {
                producer.join();
            }
            for (Worker consumer : consumers) {
                consumer.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("Ожидание потоков прервано");
            return false;
        }

        long totalPairs = 0;
        log("");
        log("========== ИТОГОВЫЙ ОТЧЁТ ==========");
        for (Worker producer : producers) {
            log(producer.getName() + ": произвёл " + producer.getHandled());
        }
        for (Worker consumer : consumers) {
            totalPairs += consumer.getPairSum();
            log(consumer.getName() + ": взял " + store.getTakenBy(consumer.getName()) + ", сумма произведений пар: " + consumer.getPairSum());
        }
        log("Произведено: " + store.getProducedCount() + ", потреблено: " + store.getConsumedCount());
        log("Сумма произведённых: " + store.getProducedSum() + ", сумма потреблённых: " + store.getConsumedSum());
        log("Общая сумма произведений пар: " + totalPairs);
        log("На складе осталось: " + store.size());

        boolean ok = store.getProducedCount() == target
                && store.getConsumedCount() == target
                && store.getProducedSum() == store.getConsumedSum()
                && store.size() == 0;
        log(ok ? "Проверка пройдена: данные не потеряны и не продублированы" : "ОШИБКА: данные рассинхронизированы");
        currentStore = null;
        return ok;
    }

    private static void typeAuthor() {
        Thread author = new Thread(() -> {
            String text = "\nВыполнили: Irimciuc Egor, Vidrasco Nichita, группа R-241\n";
            for (int i = 0; i < text.length(); i++) {
                appendToWindow(String.valueOf(text.charAt(i)));
                try {
                    Thread.sleep(60);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        });
        author.setDaemon(true);
        author.start();
    }

    public static void log(String text) {
        System.out.println(text);
        appendToWindow(text + "\n");
    }

    public static void showStock(int size, int capacity, int produced, int consumed) {
        if (stockLabel == null) return;
        SwingUtilities.invokeLater(() -> {
            stockBar.setValue(size);
            stockBar.setString(size + "/" + capacity);
            stockLabel.setText("Склад: " + size + "/" + capacity + "   Произведено: " + produced + "   Потреблено: " + consumed);
        });
    }

    public static void appendToWindow(final String text) {
        if (textArea == null) return;
        SwingUtilities.invokeLater(() -> {
            textArea.append(text);
            textArea.setCaretPosition(textArea.getDocument().getLength());
        });
    }
}
