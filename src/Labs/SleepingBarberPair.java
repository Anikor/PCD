import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import javax.swing.*;
import java.awt.*;

public class SleepingBarberPair{

    static final int BARBERS = 2;
    static final int CHAIRS = 3;
    static final int CLIENTS = 12;
    static final int HAIRCUT_MS = 1000;
    static final int ARRIVAL_MS = 400;

    static JTextArea logArea;

    static void createWindow() {
        JFrame frame = new JFrame("Sleeping Barber (pair)");

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        frame.add(new JScrollPane(logArea));
        frame.setSize(650, 500);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setVisible(true);
    }

    static void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(SleepingBarberPair::createWindow);

        WaitingRoom room = new WaitingRoom();

        ExecutorService barberPool = Executors.newFixedThreadPool(BARBERS);
        ExecutorService clientPool = Executors.newFixedThreadPool(CHAIRS + BARBERS + 2);

        for (int i = 1; i <= BARBERS; i++) {
            barberPool.execute(new Barber(i, room));
        }

        for (int i = 1; i <= CLIENTS; i++) {
            clientPool.execute(new Client(i, room));
            Thread.sleep((int) (Math.random() * ARRIVAL_MS));
        }

        clientPool.shutdown();
        clientPool.awaitTermination(60, TimeUnit.SECONDS);
        barberPool.shutdownNow();
        barberPool.awaitTermination(60, TimeUnit.SECONDS);

        log("Done: " + room.report());
    }

    static class WaitingRoom {
        private final ReentrantLock lock = new ReentrantLock();
        private final Deque<Client> chairs = new ArrayDeque<>();
        private int served = 0;
        private int left = 0;

        boolean sit(Client client) {
            lock.lock();
            try {
                if (chairs.size() == CHAIRS) {
                    left++;
                    return false;
                }
                chairs.addLast(client);
                log("Client-" + client.id + " sat down | free chairs: "
                        + (CHAIRS - chairs.size()) + "/" + CHAIRS);
                return true;
            } finally {
                lock.unlock();
            }
        }

        Client next(int barberId) throws InterruptedException {
            boolean sleeping = false;
            while (true) {
                lock.lock();
                try {
                    if (!chairs.isEmpty()) {
                        return chairs.removeFirst();
                    }
                } finally {
                    lock.unlock();
                }
                if (!sleeping) {
                    log("Barber-" + barberId + ": no clients, sleeping...");
                    sleeping = true;
                }
                Thread.sleep(100);
            }
        }

        void haircutDone() {
            lock.lock();
            try {
                served++;
            } finally {
                lock.unlock();
            }
        }

        String report() {
            lock.lock();
            try {
                return "served " + served + ", left " + left + ", total " + CLIENTS;
            } finally {
                lock.unlock();
            }
        }
    }


        static class Barber implements Runnable {
            private final int id;
            private final WaitingRoom room;

            Barber(int id, WaitingRoom room) {
                this.id = id;
                this.room = room;
            }

            @Override
            public void run() {
                try {
                    while (true) {
                        Client client = room.next(id);
                        client.barrier.await();
                        log("Barber-" + id + " is cutting hair of Client-" + client.id);
                        Thread.sleep(HAIRCUT_MS);
                        log("Barber-" + id + " finished the haircut");
                        client.barrier.await();
                        room.haircutDone();
                    }
                } catch (InterruptedException e) {
                    log("Barber-" + id + " goes home");
                } catch (BrokenBarrierException e) {
                    return;
                }
            }
        }

        static class Client implements Runnable {
            final int id;
            private final WaitingRoom room;
            final CyclicBarrier barrier = new CyclicBarrier(2);
            Client(int id, WaitingRoom room) {
                this.id = id;
                this.room = room;
            }

            @Override
            public void run() {
                if (!room.sit(this)) {
                    log("Client-" + id + ": no free chair, leaves");
                    return;
                }
                try {
                    barrier.await();
                    log("Client-" + id + " is getting a haircut");
                    barrier.await();
                    log("Client-" + id + " leaves with a new haircut");
                } catch (InterruptedException | BrokenBarrierException e) {
                    return;
                }
            }
        }
    }