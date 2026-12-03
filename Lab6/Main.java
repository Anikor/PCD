public class Main
{
    public static void main(String[] args)
    {
        Depozit depozit = new Depozit();

        for (int i = 1; i <= 3; i++)
        {
            new Producator("Producator " + i, depozit).start();
        }
        for (int i = 1; i <= 4; i++)
        {
            new Consumator("Consumator " + i, depozit).start();
        }
    }
}