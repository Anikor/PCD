import java.util.Random;

public class Producer implements Runnable {
    private final int id;
    private final Random random = new Random();

    Producer(int id) {
        this.id = id;
    }

    @Override
    public void run() {
        try {
            boolean done = false;
            while (!done) {
                for (int k = 0; k < 2; k++) {
                    int n = Main.totalProduced.getAndUpdate(v -> v < Main.TOTAL_OBJECTS ? v + 1 : v);
                    if (n >= Main.TOTAL_OBJECTS) {
                        done = true;
                        break;
                    }
                    int item = (random.nextInt(50) + 1) * 2;
                    if (Main.buffer.remainingCapacity() == 0) {
                        System.out.println("⚠️ [Производитель " + id + "] Склад заполнен, ожидайте...");
                    }
                    Main.buffer.put(item);
                    System.out.println("🧱 [Производитель " + id + "] произвел: " + item +
                            " | Всего произведено: " + (n + 1) +
                            " | Текущая емкость: " + Main.buffer.size() + "/" + Main.BUFFER_CAPACITY);
                }
            }
            System.out.println("Производитель " + id + " завершил работу");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
