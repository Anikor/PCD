import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.Semaphore;

// Doar ce folosesc ambele parti: obiectele, contoarele si cele 2 semafoare
public class Depozit
{
    static final int CAPACITATE = 5;
    static final int TOTAL = 45;

    final Queue<Integer> obiecte = new LinkedList<>();
    int produse = 0;
    int consumate = 0;

    // La inceput producatorii au 5 permise (5 locuri de umplut)
    final Semaphore randProducatori = new Semaphore(CAPACITATE);
    // La inceput consumatorii au 0 permise, deci asteapta
    final Semaphore randConsumatori = new Semaphore(0);

    final Fereastra fereastra = new Fereastra(CAPACITATE);
}