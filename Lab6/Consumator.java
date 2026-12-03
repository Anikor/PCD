public class Consumator extends Thread
{
    // obiect comun pe care se sincronizeaza toti consumatorii
    private static final Object cheie = new Object();
    private final Depozit dep;

    public Consumator(String nume, Depozit dep)
    {
        super(nume);
        this.dep = dep;
    }

    @Override
    public void run()
    {
        boolean continua = true;
        try
        {
            while (continua)
            {
                // asteapta pana e randul consumatorilor (depozitul plin)
                dep.randConsumatori.acquire();
                synchronized (cheie)
                {
                    if (dep.consumate == Depozit.TOTAL)
                    {
                        dep.randConsumatori.release(); // trezeste urmatorul consumator ca sa iasa si el
                        continua = false;
                    }
                    else
                    {
                        int obiect = dep.obiecte.remove();
                        dep.consumate++;
                        dep.fereastra.scrie(getName() + " a consumat " + obiect
                                + " | stoc " + dep.obiecte.size() + "/" + Depozit.CAPACITATE
                                + " | total consumate " + dep.consumate, dep.obiecte.size());

                        if (dep.obiecte.isEmpty())
                        {
                            dep.fereastra.scrie("<<< Depozitul e gol", 0);
                            if (dep.consumate == Depozit.TOTAL)
                            {
                                dep.fereastra.scrie("=== Gata: " + Depozit.TOTAL
                                        + " obiecte produse si consumate ===", 0);
                                dep.randConsumatori.release(); // trezeste consumatorii care asteapta, ca sa iasa
                            }
                            // dam randul producatorilor: 5 locuri libere
                            dep.randProducatori.release(Depozit.CAPACITATE);
                        }
                    }
                }
                Thread.sleep(200);
            }
        }
        catch (InterruptedException e)
        {
            e.printStackTrace();
        }
    }
}