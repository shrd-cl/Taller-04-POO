import dominio.*;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;
import gui.*;
import javax.sound.sampled.*;
import java.util.Arrays;
public class Prueba {
 public static void main(String[] args) throws Exception {
  SistemaImpl s=SistemaImpl.getInstancia(); s.cargar();
  if(s.biblioteca.size()<5 || !s.avisos.isEmpty()) throw new AssertionError("Carga");
  if(!(s.biblioteca.get(0) instanceof Cancion) || !(s.biblioteca.get(3) instanceof Episodio)) throw new AssertionError("Factory");
  byte[] b={0,0,50,20,0,0,-10,-20}; AudioFormat f=new AudioFormat(44100,16,1,true,false);
  if(!Arrays.equals(b,new Preset("Flat",1,1,1).procesar(b,f))) throw new AssertionError("Flat");
  if(Arrays.equals(b,new Preset("Bass",2,1,1).procesar(b,f))) throw new AssertionError("EQ");
  if(s!=SistemaImpl.getInstancia()) throw new AssertionError("Singleton");
  s.biblioteca.get(0).sumarSegundos(60); s.biblioteca.get(0).registrarEscucha();
  if(!s.estadisticas().contains("Neon Drive")) throw new AssertionError("Visitor");
  for(Audio a:s.biblioteca) if(!Double.isFinite(a.duracion())) throw new AssertionError("WAV");
  System.out.println("OK: carga, Factory, Singleton, Visitor, EQ Flat y Bass, duraciones WAV");
 }
}
