import javax.swing.*;
import java.awt.BorderLayout;

public class Fereastra extends JFrame
{
    private final JTextArea text = new JTextArea();
    private final JProgressBar stoc;

    public Fereastra(int capacitate)
    {
        super("Lab 6 - Producator / Consumator");
        stoc = new JProgressBar(0, capacitate);
        stoc.setStringPainted(true);
        stoc.setString("Depozit: 0 / " + capacitate);
        text.setEditable(false);

        add(stoc, BorderLayout.NORTH);
        add(new JScrollPane(text), BorderLayout.CENTER);
        setSize(500, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);
    }

    public void scrie(String mesaj, int nrObiecte)
    {
        System.out.println(mesaj);
        // fereastra se actualizeaza din firul ei (al Swing-ului)
        SwingUtilities.invokeLater(() ->
        {
            text.append(mesaj + "\n");
            text.setCaretPosition(text.getDocument().getLength());
            stoc.setValue(nrObiecte);
            stoc.setString("Depozit: " + nrObiecte + " / " + stoc.getMaximum());
        });
    }
}
