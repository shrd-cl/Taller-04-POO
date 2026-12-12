package strategy;
import dominio.*;
import factory.*;
import visitor.*;
import sistema.*;
import singleton.*;
import javax.sound.sampled.AudioFormat;
/** Strategy: contrato para procesar muestras originales. */
public interface Estrategia
{
    /** Procesa las muestras de audio con la estrategia. */
    byte[] procesar(byte[] original, AudioFormat formato);
    /** Devuelve los multiplicadores de las bandas. */
    double[] bandas();
}
