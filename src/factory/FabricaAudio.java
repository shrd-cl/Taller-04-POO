package factory;
import dominio.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;
/** Factory: interpreta registros y crea el subtipo adecuado. */
public class FabricaAudio
{
    /** Construye un audio a partir de un registro. */
    public static Audio crear(String linea)
    {
        String[] p=linea.split(";",-1);
        if(p.length!=6) throw new IllegalArgumentException("Registro inválido");
        switch(p[0].trim().toLowerCase())
        {
            case "cancion": return new Cancion(p[1],p[2],p[3],p[4],p[5]);
            case "podcast": return new Episodio(p[1],p[2],Integer.parseInt(p[3]),p[4],p[5]);
            default: throw new IllegalArgumentException("Tipo desconocido");
        }
    }
}
