package dominio;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;

/** Elemento reproducible de la biblioteca. */
public abstract class Audio
{
    private final String titulo, autor, sonido, portada;
    private int escuchas, saltos;
    private double segundos;
    protected Audio(String titulo, String autor, String sonido, String portada)
    {
        this.titulo = titulo; this.autor = autor; this.sonido = sonido; this.portada = portada;
    }
    /** Devuelve el título. */
    public String getTitulo() { return titulo; }
    /** Devuelve el autor. */
    public String getAutor() { return autor; }
    /** Devuelve la ruta de audio. */
    public String getSonido() { return sonido; }
    /** Devuelve la ruta de portada. */
    public String getPortada() { return portada; }
    /** Devuelve el número de reproducciones iniciadas. */
    public int getEscuchas() { return escuchas; }
    /** Devuelve el número de saltos manuales. */
    public int getSaltos() { return saltos; }
    /** Devuelve los segundos reproducidos. */
    public double getSegundos() { return segundos; }
    /** Registra una reproducción. */
    public void registrarEscucha() { escuchas++; }
    /** Registra un salto. */
    public void registrarSalto() { saltos++; }
    /** Acumula tiempo de reproducción. */
    public void sumarSegundos(double cantidad) { segundos+=cantidad; }
    /** Despacha la operación al visitante según el tipo de audio. */
    public abstract void aceptar(Visitante visitante);
    /** Devuelve una representación textual. */
    public String toString() { return titulo + " - " + autor; }
    /** Obtiene la duración del audio. */
    public double duracion()
    {
        try (var flujo = javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.File(sonido)))
        { return flujo.getFrameLength() / flujo.getFormat().getFrameRate(); }
        catch (Exception e) { return Double.POSITIVE_INFINITY; }
    }
}
