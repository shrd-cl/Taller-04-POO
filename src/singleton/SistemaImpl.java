package singleton;
import dominio.*;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import java.util.*;
import java.nio.file.*;
import javax.sound.sampled.*;
/** Singleton: conserva un único estado de reproducción y biblioteca. */
public class SistemaImpl implements Sistema
{
    private static final SistemaImpl instancia=new SistemaImpl();
    /** Devuelve la instancia única del sistema. */
    public static SistemaImpl getInstancia() { return instancia; }
    private SistemaImpl() { }
    public final ArrayList<Audio> biblioteca=new ArrayList<>();
    public final ArrayList<String> avisos=new ArrayList<>();
    public final LinkedHashMap<String,ArrayList<Cancion>> listas=new LinkedHashMap<>();
    private final ArrayList<Audio> cola=new ArrayList<>(), historial=new ArrayList<>(), ordenOriginal=new ArrayList<>();
    public Audio actual;
    public long versionAudio;
    private Clip clip;
    private int volumen = 100;
    private AudioFormat formato;
    private byte[] original, datos;
    private Estrategia estrategia=new Preset("Flat",1,1,1);
    private String modo="Normal";
    private boolean activo;
    private long ultimo;
    /** Carga los registros de biblioteca. */
    public void cargar() throws Exception
    {
        biblioteca.clear(); avisos.clear();
        int n=0;
        for(String linea:Files.readAllLines(Path.of("biblioteca.txt")))
        {
            n++; if(linea.isBlank()) continue;
            try { biblioteca.add(FabricaAudio.crear(linea)); }
            catch(Exception e) { avisos.add("Línea "+n+": "+e.getMessage()); }
        }
        if (Files.isDirectory(importados)) {
            try (var archivos = Files.list(importados)) {
                archivos.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().endsWith(".wav"))
                    .sorted().map(this::cancionLocal).forEach(biblioteca::add);
            }
        }
    }

    private final Path importados = Path.of("sonidos", "importados");

    private Cancion cancionLocal(Path wav) {
        String nombre = wav.getFileName().toString();
        Path portada = wav.resolveSibling(nombre + ".jpg");
        return new Cancion(nombre.substring(0, nombre.length()-4), "Local", "", wav.toString(),
            Files.isRegularFile(portada) ? portada.toString() : "");
    }

    public Cancion importarMp3(Path origen) throws Exception {
        String nombre = origen.getFileName().toString();
        if (!nombre.toLowerCase(Locale.ROOT).endsWith(".mp3"))
            throw new IllegalArgumentException("Selecciona un archivo .mp3");
        Files.createDirectories(importados);
        Path temporal = Files.createTempFile(importados, "audio-", ".tmp");
        try {
            try (var entrada = new java.io.BufferedInputStream(Files.newInputStream(origen))) {
                new javazoom.jl.converter.Converter().convert(entrada, temporal.toString(), null, null);
            }
            try (var audio = AudioSystem.getAudioInputStream(temporal.toFile())) {
                if (audio.getFrameLength() <= 0) throw new java.io.IOException("El archivo no contiene audio.");
            }
            String titulo = nombre.substring(0, nombre.length()-4);
            for (int n = 1; ; n++) {
                Path destino = importados.resolve(titulo + (n == 1 ? "" : " (" + n + ")") + ".wav");
                try {
                    Files.move(temporal, destino);
                    guardarPortada(origen, destino);
                    return cancionLocal(destino);
                } catch (FileAlreadyExistsException repetido) {
                    // Conserva ambos archivos cuando tienen el mismo nombre.
                }
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }
    private void guardarPortada(Path mp3, Path wav) {
        try {
            var etiqueta = new com.mpatric.mp3agic.Mp3File(mp3.toString()).getId3v2Tag();
            if (etiqueta == null) return;
            byte[] bytes = etiqueta.getAlbumImage();
            if (bytes == null || bytes.length == 0) return;
            try (var entrada = javax.imageio.ImageIO.createImageInputStream(new java.io.ByteArrayInputStream(bytes))) {
                var lectores = javax.imageio.ImageIO.getImageReaders(entrada);
                if (!lectores.hasNext()) return;
                var lector = lectores.next();
                try {
                    lector.setInput(entrada);
                    var parametros = lector.getDefaultReadParam();
                    int paso = Math.max(1, Math.max(lector.getWidth(0), lector.getHeight(0)) / 320);
                    parametros.setSourceSubsampling(paso, paso, 0, 0);
                    var imagen = lector.read(0, parametros);
                    var miniatura = new java.awt.image.BufferedImage(imagen.getWidth(), imagen.getHeight(),
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                    var pincel = miniatura.createGraphics();
                    try { pincel.drawImage(imagen, 0, 0, null); } finally { pincel.dispose(); }
                    javax.imageio.ImageIO.write(miniatura, "jpg", wav.resolveSibling(wav.getFileName() + ".jpg").toFile());
                } finally { lector.dispose(); }
            }
        } catch (Exception ignorada) {
            // Una etiqueta dañada no impide importar el audio.
        }
    }

    /** Inicia la reproducción del audio seleccionado. */
    public void reproducir(Audio audio) throws Exception
    {
        cola.clear(); historial.clear(); ordenOriginal.clear();
        if(audio instanceof Episodio)
        {
            Episodio episodio=(Episodio)audio;
            ArrayList<Episodio> grupo=new ArrayList<>();
            for(Audio a:biblioteca) if(a instanceof Episodio && a.getAutor().equals(audio.getAutor())) grupo.add((Episodio)a);
            grupo.sort(Comparator.comparingInt(e->e.getNumero()));
            int i=grupo.indexOf(episodio);
            for(int j=1;j<grupo.size();j++) cola.add(grupo.get((i+j)%grupo.size()));

        }
        abrir(audio);
    }
    /** Prepara la cola de reproducción de la lista. */
    public void playlist(List<Cancion> canciones) throws Exception
    {
        if(canciones.isEmpty()) throw new IllegalArgumentException("Playlist vacía");
        cola.clear(); historial.clear(); ordenOriginal.clear(); cola.addAll(canciones); ordenOriginal.addAll(canciones); ordenar(); abrir(cola.remove(0));
    }
    /** Ordena la cola pendiente según el modo. */
    private void ordenar()
    {
        if(modo.equals("Aleatorio")) Collections.shuffle(cola);
        else if(modo.equals("Según duración")) cola.sort(Comparator.comparingDouble(Audio::duracion));
        else cola.sort(Comparator.comparingInt(ordenOriginal::indexOf));
    }
    /** Cambia el orden de los elementos pendientes. */
    public void modo(String m) { modo=m; if(!(actual instanceof Episodio)) ordenar(); }
    /** Abre el audio y prepara el dispositivo. */
    private void abrir(Audio audio) throws Exception
    {
        try(AudioInputStream f=AudioSystem.getAudioInputStream(new java.io.File(audio.getSonido())))
        {
            AudioFormat nuevo=f.getFormat(); byte[] bytes=f.readAllBytes();
            byte[] procesado=estrategia.procesar(bytes,nuevo);
            Clip siguiente=AudioSystem.getClip();
            try { siguiente.open(nuevo,procesado,0,procesado.length); aplicarVolumen(siguiente); }
            catch(Exception e) { siguiente.close(); throw e; }
            registrar(); if(clip!=null) clip.close();
            clip=siguiente; formato=nuevo; original=bytes; datos=procesado; actual=audio;
            versionAudio++; actual.registrarEscucha(); ultimo=0; activo=true; clip.start();
        }
    }
    /** Acumula el tiempo transcurrido. */
    private void registrar()
    {
        if(clip!=null && actual!=null)
        {
            long p=clip.getMicrosecondPosition(); actual.sumarSegundos(Math.max(0,p-ultimo)/1000000.0); ultimo=p;
        }
    }
    /** Avanza al siguiente elemento de la cola. */
    public void siguiente(boolean manual) throws Exception
    {
        registrar();
        if(actual==null) return;
        if(manual && actual instanceof Cancion && posicion()<duracion()) actual.registrarSalto();
        if(cola.isEmpty() && actual instanceof Episodio) cola.add(actual);
        if(cola.isEmpty()) { if(clip!=null) clip.stop(); activo=false; return; }
        Audio anterior=actual, proximo=cola.get(0); abrir(proximo); cola.remove(0); historial.add(anterior);
        if(anterior instanceof Episodio && anterior!=proximo) cola.add(anterior); 
    }
    /** Regresa al elemento anterior. */
    public void anterior() throws Exception
    {
        if(historial.isEmpty()) return;
        Audio viejo=actual, previo=historial.get(historial.size()-1); abrir(previo); historial.remove(historial.size()-1); cola.add(0,viejo);
    }
    /** Alterna pausa y reproducción. */
    public void pausa()
    {
        if(clip==null) return; registrar();
        if(activo) { clip.stop(); activo=false; }
        else { if(posicion()>=duracion()) { clip.setFramePosition(0); ultimo=0; } clip.start(); activo=true; }
    }
    /** Aplica una estrategia conservando la posición. */
    public void ecualizar(Estrategia e) throws Exception
    {
        if(clip==null) { estrategia=e; return; }
        byte[] nuevos=e.procesar(original,formato); boolean sonar=activo;
        Clip nuevo=AudioSystem.getClip();
        try { nuevo.open(formato,nuevos,0,nuevos.length); aplicarVolumen(nuevo); }
        catch(Exception ex) { nuevo.close(); throw ex; }
        registrar(); long p=clip.getMicrosecondPosition(); clip.close(); clip=nuevo;
        clip.setMicrosecondPosition(p); ultimo=p; datos=nuevos; estrategia=e; if(sonar) clip.start();
    }
    public void ajustarVolumen(int porcentaje)
    {
        volumen = Math.max(0, Math.min(100, porcentaje));
        if (clip != null) aplicarVolumen(clip);
    }

    private void aplicarVolumen(Clip salida)
    {
        if (salida.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl ganancia = (FloatControl) salida.getControl(FloatControl.Type.MASTER_GAIN);
            float db = volumen == 0 ? ganancia.getMinimum() : (float)(20 * Math.log10(volumen / 100.0));
            ganancia.setValue(Math.max(ganancia.getMinimum(), Math.min(db, ganancia.getMaximum())));
        } else if (salida.isControlSupported(FloatControl.Type.VOLUME)) {
            FloatControl nivel = (FloatControl) salida.getControl(FloatControl.Type.VOLUME);
            nivel.setValue(nivel.getMinimum() + (nivel.getMaximum() - nivel.getMinimum()) * volumen / 100f);
        }
        if (salida.isControlSupported(BooleanControl.Type.MUTE))
            ((BooleanControl) salida.getControl(BooleanControl.Type.MUTE)).setValue(volumen == 0);
    }

    public void irA(long microsegundos)
    {
        if (clip == null) return;
        registrar();
        boolean continuar = activo;
        clip.stop();
        clip.setMicrosecondPosition(Math.max(0, Math.min(microsegundos, duracion())));
        ultimo = clip.getMicrosecondPosition();
        if (continuar && ultimo < duracion()) clip.start();
    }
    /** Devuelve la posición en microsegundos. */
    public long posicion() { return clip==null?0:clip.getMicrosecondPosition(); }
    /** Obtiene la duración del audio. */
    public long duracion() { return clip==null?0:clip.getMicrosecondLength(); }
    /** Indica si la reproducción está activa. */
    public boolean activo() { return activo; }
    /** Actualiza el estado de reproducción. */
    public void actualizar() throws Exception
    {
        registrar(); if(activo && clip!=null && !clip.isRunning() && posicion()>=duracion()-1000) { activo=false; siguiente(false); }
    }
    /** Calcula el nivel RMS en decibeles. */
    public double db()
    {
        if(clip==null || formato.getSampleSizeInBits()!=16 || formato.isBigEndian() || !formato.getEncoding().equals(AudioFormat.Encoding.PCM_SIGNED)) return -60;
        int inicio=clip.getFramePosition()*formato.getFrameSize(); int fin=Math.min(datos.length,inicio+(int)(formato.getFrameRate()*0.03)*formato.getFrameSize());
        double suma=0; int n=0;
        for(int i=inicio;i+1<fin;i+=2) { short x=(short)((datos[i+1]<<8)|(datos[i]&255)); suma+=(double)x*x; n++; }
        return n==0?-60:Math.max(-60,20*Math.log10(Math.sqrt(suma/n)/32768.0));
    }
    /** Genera un resumen de escucha. */
    public String estadisticas() { registrar(); Estadisticas e=new Estadisticas(); for(Audio a:biblioteca) a.aceptar(e); return e.toString(); }
}
