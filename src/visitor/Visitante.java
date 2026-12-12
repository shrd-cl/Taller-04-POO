package visitor;
import dominio.*;
import factory.*;
import strategy.*;
import sistema.*;
import singleton.*;
/** Visitor: operaciones diferenciadas según el tipo de audio. */
public interface Visitante
{
    /** Acumula estadísticas del audio recibido. */
    void visitar(Cancion c);
    /** Acumula estadísticas del audio recibido. */
    void visitar(Episodio e);
}
