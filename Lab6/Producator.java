import java.util.Random;
import java.util.concurrent.locks.ReentrantLock;

public class Producator extends Thread
{
    // un singur lacat comun pentru toti producatorii
    private static final ReentrantLock lacat = new ReentrantLock(true);
    private final Depozit depozit;
    private final Random random = new Random();

    public Producator(String nume, Depozit depozit)
    {
        super(nume);
        this.depozit = depozit;
    }

    @Override
    public void run()
    {
        try
        {
            while (true)
            {
                // asteapta pana e randul producatorilor (depozitul gol)
                depozit.randProducatori.acquire();
                lacat.lock();
                try
                {
                    if (depozit.produse == Depozit.TOTAL)
                    {
                        return;
                    }
                    int numar = random.nextInt(50) * 2 + 1; // numar impar 1..99
                    depozit.obiecte.add(numar);
                    depozit.produse++;
                    depozit.fereastra.scrie(getName() + " a produs " + numar
                            + " | stoc " + depozit.obiecte.size() + "/" + Depozit.CAPACITATE
                            + " | total produse " + depozit.produse, depozit.obiecte.size());

                    if (depozit.obiecte.size() == Depozit.CAPACITATE)
                    {
                        depozit.fereastra.scrie(">>> Depozitul e plin", Depozit.CAPACITATE);
                        // dam randul consumatorilor: 5 permise, cate unul pentru fiecare obiect
                        depozit.randConsumatori.release(Depozit.CAPACITATE);
                    }
                }
                finally
                {
                    lacat.unlock();
                }
                Thread.sleep(300);
            }
        }
        catch (InterruptedException e)
        {
            e.printStackTrace();
        }
    }
}