package app;
import gui.Ventana;
/** Punto de entrada de la aplicación. */
public class App
{
    /** Inicia la interfaz en el hilo de eventos. */
    public static void main(String[] args)
    {
        javax.swing.SwingUtilities.invokeLater(() -> new Ventana().setVisible(true));
    }
}
