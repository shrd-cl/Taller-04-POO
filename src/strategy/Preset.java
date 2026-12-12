package strategy;
import dominio.*;
import factory.*;
import visitor.*;
import sistema.*;
import singleton.*;
import javax.sound.sampled.AudioFormat;
/** Ecualización de tres bandas con suavizado por canal. */
public class Preset implements Estrategia
{
    public final String nombre;
    private final double g,m,a;
    public Preset(String n,double g,double m,double a) { nombre=n; this.g=g; this.m=m; this.a=a; }
    /** Devuelve los multiplicadores de las bandas. */
    public double[] bandas() { return new double[]{g,m,a}; }
    /** Devuelve una representación textual. */
    public String toString() { return nombre; }
    /** Procesa las muestras de audio con la estrategia. */
    public byte[] procesar(byte[] original,AudioFormat f)
    {
        byte[] datos=original.clone();
        if(f.getSampleSizeInBits()!=16 || f.isBigEndian() || !f.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED) || (g==1 && m==1 && a==1)) return datos;
        int canales=f.getChannels(); double[] fuerte=new double[canales], leve=new double[canales];
        double k1=1-Math.exp(-2*Math.PI*250/f.getSampleRate()), k2=1-Math.exp(-2*Math.PI*4000/f.getSampleRate());
        for(int i=0;i+1<datos.length;i+=2)
        {
            int c=(i/2)%canales; short x=(short)((original[i+1]<<8)|(original[i]&255));
            fuerte[c]+=k1*(x-fuerte[c]); leve[c]+=k2*(x-leve[c]);
            double graves=fuerte[c], agudos=x-leve[c], medios=x-graves-agudos;
            int y=(int)Math.round(Math.max(-32768,Math.min(32767,graves*g+medios*m+agudos*a)));
            datos[i]=(byte)y; datos[i+1]=(byte)(y>>8);
        }
        return datos;
    }
}
