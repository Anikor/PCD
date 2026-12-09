// Individual work: Sleeping Barber - PAIR version (two students, one file)
// Student 1 (me):        WaitingRoom      -> ReentrantLock (lock/unlock) only
// Student 2 (colleague): Barber, Client   -> CyclicBarrier (barber and client meet at a barrier)
// COMMON part: constants, window, log, main (the two thread pools)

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

    // =====================================================
    // COMMON PART (agreed together)
    // =====================================================
    static final int BARBERS = 2;       // number of barbers
    static final int CHAIRS = 3;        // chairs in the waiting room
    static final int CLIENTS = 12;      // clients in total
    static final int HAIRCUT_MS = 1000; // haircut duration
    static final int ARRIVAL_MS = 400;  // max pause between two clients
    static final int CHECK_MS = 100;    // how often a sleeping barber checks the room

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

    // Можно вызывать из любого потока; окно меняется только в потоке Swing
    static void log(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    // Договор между частями:
    //  - WaitingRoom (часть 1) даёт три метода: sit(client), next(barberId), haircutDone()
    //  - Client (часть 2) имеет поле id и свой барьер barrier на двоих (клиент + парикмахер)
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(SleepingBarberPairLock::createWindow);

        WaitingRoom room = new WaitingRoom();

        ExecutorService barberPool = Executors.newFixedThreadPool(BARBERS);
        // Потоков хватает на всех, кто может одновременно сидеть и стричься (3 + 2),
        // плюс запас, чтобы лишний клиент мог прийти и уйти
        ExecutorService clientPool = Executors.newFixedThreadPool(CHAIRS + BARBERS + 2);

        for (int i = 1; i <= BARBERS; i++) {
            barberPool.execute(new Barber(i, room));
        }

        for (int i = 1; i <= CLIENTS; i++) {
            clientPool.execute(new Client(i, room));
            Thread.sleep((int) (Math.random() * ARRIVAL_MS));
        }

        clientPool.shutdown();                              // new clients will not come
        clientPool.awaitTermination(60, TimeUnit.SECONDS);  // client finishes only after his haircut (or when he leaves)
        barberPool.shutdownNow();                           // wake up sleeping barbers and stop them
        barberPool.awaitTermination(5, TimeUnit.SECONDS);

        log("Done: " + room.report());
    }

    // =====================================================
    // PART OF STUDENT 1 (me): WAITING ROOM
    // Only ReentrantLock (lock/unlock). The barber "sleeps" with Thread.sleep and checks again.
    // =====================================================
    static class WaitingRoom {
        private final ReentrantLock lock = new ReentrantLock();
        private final Deque<Client> chairs = new ArrayDeque<>();  // клиенты на стульях
        private int served = 0;
        private int left = 0;

        // Клиент пытается сесть. true - сел, false - мест нет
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

        // Парикмахер берёт следующего клиента; если никого нет - спит и проверяет снова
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
                Thread.sleep(CHECK_MS); // замок отпущен, пока спим
            }
        }

        // Парикмахер закончил стрижку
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

    // =====================================================
    // PART OF STUDENT 2 (colleague): BARBER and CLIENT
    // CyclicBarrier for two parties: the client and the barber
    // =====================================================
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
                    Client client = room.next(id);   // sleeps here if the room is empty
                    client.barrier.await();          // meet the client: haircut starts when both are here
                    log("Barber-" + id + " is cutting hair of Client-" + client.id);
                    Thread.sleep(HAIRCUT_MS);
                    log("Barber-" + id + " finished the haircut");
                    client.barrier.await();          // finish together with the client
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
        final CyclicBarrier barrier = new CyclicBarrier(2); // this client + one barber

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
                barrier.await();                     // wait for the barber
                log("Client-" + id + " is getting a haircut");
                barrier.await();                     // wait until the haircut is finished
                log("Client-" + id + " leaves with a new haircut");
            } catch (InterruptedException | BrokenBarrierException e) {
                return;
            }
        }
    }
}