public class Consumer implements Runnable {
    private final int id;

    Consumer(int id) {
        this.id = id;
    }

    @Override
    public void run() {
        try {
            while (Main.consumerCounters.get(id).get() < Main.CONSUMER_GOAL) {
                if (Main.buffer.isEmpty()) {
                    System.out.println("⚠️ [Потребитель " + id + "] Склад пуст, ожидайте...");
                }
                int item = Main.buffer.take();
                Main.consumerCounters.get(id).incrementAndGet();
                int consumed = Main.totalConsumed.incrementAndGet();
                System.out.println("🍽 [Потребитель " + id + "] потреблял: " + item +
                        " | Всего потреблено: " + Main.consumerCounters.get(id).get() +
                        " | В складе: " + Main.buffer.size() +
                        " | Всего: " + consumed);
                Thread.sleep(300);
            }
            System.out.println("✅ [Потребитель " + id + "] был удовлетворен " + Main.CONSUMER_GOAL + " объектами!");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
