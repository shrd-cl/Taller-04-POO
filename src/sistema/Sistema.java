package sistema;
import dominio.*;
import factory.*;
import strategy.*;
import visitor.*;
import singleton.*;
import java.util.*;
/** Contrato de operaciones del reproductor. */
public interface Sistema
{
    /** Carga los registros de biblioteca. */
    void cargar() throws Exception;
    /** Inicia la reproducción del audio seleccionado. */
    void reproducir(Audio audio) throws Exception;
    /** Prepara la cola de reproducción de la lista. */
    void playlist(List<Cancion> canciones) throws Exception;
    /** Avanza al siguiente elemento de la cola. */
    void siguiente(boolean manual) throws Exception;
    /** Regresa al elemento anterior. */
    void anterior() throws Exception;
    /** Alterna pausa y reproducción. */
    void pausa();
    /** Aplica una estrategia conservando la posición. */
    void ecualizar(Estrategia estrategia) throws Exception;
    /** Cambia el orden de los elementos pendientes. */
    void modo(String modo);
}
