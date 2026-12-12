package visitor;
import dominio.*;
import factory.*;
import strategy.*;
import sistema.*;
import singleton.*;
/** Acumula estadísticas sin introducir cálculos en las entidades. */
public class Estadisticas implements Visitante
{
    double canciones, podcasts;
    int distintas;
    Cancion favorita, saltada;
    /** Acumula estadísticas del audio recibido. */
    public void visitar(Cancion c)
    {
        canciones+=c.getSegundos();
        if(c.getEscuchas()>0) distintas++;
        if(c.getEscuchas()>0 && (favorita==null || c.getEscuchas()>favorita.getEscuchas())) favorita=c;
        if(c.getSaltos()>0 && (saltada==null || c.getSaltos()>saltada.getSaltos())) saltada=c;
    }
    /** Acumula estadísticas del audio recibido. */
    public void visitar(Episodio e) { podcasts+=e.getSegundos(); }
    /** Devuelve una representación textual. */
    public String toString()
    {
        return String.format("Minutos reproducidos: %.2f%nCanción más escuchada: %s%nCanción más saltada: %s%nCanciones distintas: %d%nMinutos canciones / podcasts: %.2f / %.2f",(canciones+podcasts)/60,favorita==null?"Sin datos":favorita.getTitulo(),saltada==null?"Sin datos":saltada.getTitulo(),distintas,canciones/60,podcasts/60);
    }
}
