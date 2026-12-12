package dominio;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;
/** Episodio asociado a un podcast por su nombre. */
public class Episodio extends Audio
{
    private final int numero;
    public Episodio(String t,String a,int n,String s,String p) { super(t,a,s,p); numero=n; }
    /** Devuelve numero. */
    public int getNumero() { return numero; }
    /** Despacha la operación al visitante según el tipo de audio. */
    public void aceptar(Visitante v) { v.visitar(this); }
}
