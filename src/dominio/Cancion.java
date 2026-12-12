package dominio;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;
/** Canción que puede pertenecer a playlists. */
public class Cancion extends Audio
{
    private final String genero;
    public Cancion(String t, String a, String g, String s, String p) { super(t,a,s,p); genero=g; }
    /** Devuelve genero. */
    public String getGenero() { return genero; }
    /** Despacha la operación al visitante según el tipo de audio. */
    public void aceptar(Visitante v) { v.visitar(this); }
}
