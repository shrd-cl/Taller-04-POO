package gui;
import dominio.*;
import factory.*;
import strategy.*;
import visitor.*;
import sistema.*;
import singleton.*;

import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.*;
import javax.swing.event.*;
import javax.imageio.ImageIO;
import java.io.File;

/** Interfaz gráfica retro del reproductor. */
public class Ventana extends JFrame
{
    private final SistemaImpl sistema=SistemaImpl.getInstancia();
    private final Color fondo=new Color(24,20,47), panel=new Color(45,35,77), rosa=new Color(255,79,163), cyan=new Color(51,214,255);
    private final DefaultListModel<Audio> modelo=new DefaultListModel<>();
    private final JList<Audio> biblioteca=new JList<>(modelo);
    private final DefaultListModel<Cancion> canciones=new DefaultListModel<>();
    private final JList<Cancion> contenido=new JList<>(canciones);
    private final JComboBox<String> listas=new JComboBox<>();
    private final JTextField buscar=new JTextField();
    private final JLabel titulo=new JLabel("SIN REPRODUCCIÓN"), tiempo=new JLabel("00:00 / 00:00"), portada=new JLabel();
    private final JSlider progreso = new JSlider(0, 1000, 0);
    private boolean actualizandoProgreso;
    private final JTextArea wrapped=new JTextArea();
    private final Onda onda=new Onda();
    private Audio mostrado;
    private long versionMostrada=-1;
    private final JButton pausa=new JButton("PAUSAR / PLAY");
    private final Preset[] presets={new Preset("Flat",1,1,1),new Preset("Bass Boost",2,1,1),new Preset("High Boost",1,1,2),new Preset("Vocal",.6,1.6,.8),new Preset("Clásica",1.2,1,1.5),new Preset("Jazz",1.4,.8,1.2),new Preset("Pop",.8,1.4,1.2),new Preset("Rock",1.8,.7,1.6)};
    private interface Accion { void ejecutar() throws Exception; }
    /** Construye la ventana y conecta sus controles. */
    public Ventana()
    {
        super("SPOOtify // VICE FM");
        UIManager.put("Panel.background",fondo); UIManager.put("Label.foreground",cyan);
        UIManager.put("Button.background",panel); UIManager.put("Button.foreground",rosa);
        UIManager.put("List.background",panel); UIManager.put("List.foreground",Color.WHITE);
        UIManager.put("List.selectionBackground",rosa); UIManager.put("List.selectionForeground",fondo);
        UIManager.put("TabbedPane.background",panel); UIManager.put("TabbedPane.foreground",Color.WHITE);
        UIManager.put("ComboBox.background",panel); UIManager.put("ComboBox.foreground",Color.WHITE);
        setDefaultCloseOperation(EXIT_ON_CLOSE); setSize(1000,700); setMinimumSize(new Dimension(760,540)); setLocationRelativeTo(null);
        JPanel raiz=new JPanel(new BorderLayout(8,8)); raiz.setBorder(BorderFactory.createEmptyBorder(12,12,12,12)); setContentPane(raiz);
        JLabel logo=new JLabel("SPOOtify  //  VICE FM"); logo.setForeground(rosa); logo.setFont(new Font(Font.MONOSPACED,Font.BOLD,28)); raiz.add(logo,BorderLayout.NORTH);
        JTabbedPane pestanas=new JTabbedPane(); pestanas.addTab("BIBLIOTECA",panelBiblioteca()); pestanas.addTab("PLAYLISTS",panelListas()); pestanas.addTab("ECUALIZADOR",panelEQ());
        wrapped.setEditable(false); wrapped.setBackground(panel); wrapped.setForeground(cyan); wrapped.setFont(new Font(Font.MONOSPACED,Font.PLAIN,16)); pestanas.addTab("WRAPPED",new JScrollPane(wrapped));
        raiz.add(pestanas,BorderLayout.CENTER); raiz.add(panelReproductor(),BorderLayout.SOUTH);
        intentar(()->{sistema.cargar(); filtrar(); if(!sistema.avisos.isEmpty()) JOptionPane.showMessageDialog(this,String.join("\n",sistema.avisos));});
        new javax.swing.Timer(80,e->actualizar()).start();
    }
    /** Ejecuta una acción y muestra los errores. */
    private void intentar(Accion a)
    {
        try { a.ejecutar(); }
        catch(Exception e) { JOptionPane.showMessageDialog(this,e.getMessage()==null?e.toString():e.getMessage(),"SPOOtify",JOptionPane.WARNING_MESSAGE); }
    }
    /** Crea un botón y conecta su acción. */
    private JButton boton(String nombre,Accion a)
    {
        JButton b=new JButton(nombre); b.setFont(new Font(Font.MONOSPACED,Font.BOLD,12)); b.setFocusPainted(false); b.addActionListener(e->intentar(a)); return b;
    }
    /** Construye los controles de biblioteca. */
    private JPanel panelBiblioteca()
    {
        JPanel p=new JPanel(new BorderLayout(6,6)); buscar.setToolTipText("Título, artista o género"); buscar.setBackground(panel); buscar.setForeground(Color.WHITE); buscar.setCaretColor(cyan);
        JPanel cab=new JPanel(new BorderLayout()); cab.add(new JLabel(" BUSCAR  "),BorderLayout.WEST); cab.add(buscar); p.add(cab,BorderLayout.NORTH);
        buscar.getDocument().addDocumentListener(new DocumentListener(){ public void insertUpdate(DocumentEvent e){filtrar();} public void removeUpdate(DocumentEvent e){filtrar();} public void changedUpdate(DocumentEvent e){filtrar();}});
        p.add(new JScrollPane(biblioteca)); JPanel botones=new JPanel(); botones.add(boton("REPRODUCIR",()->{Audio a=biblioteca.getSelectedValue(); if(a==null) throw new Exception("Selecciona un audio"); sistema.reproducir(a);}));
        JButton agregar = new JButton("AÑADIR MP3");
        agregar.addActionListener(e -> elegirMp3(agregar));
        botones.add(agregar);
        botones.add(boton("AGREGAR A PLAYLIST",()->{String n=(String)listas.getSelectedItem(); if(n==null) throw new Exception("Crea una playlist primero"); for(Audio a:biblioteca.getSelectedValuesList()) if(!(a instanceof Cancion)) throw new Exception("Los podcasts no se agregan a playlists"); for(Audio a:biblioteca.getSelectedValuesList()) if(!sistema.listas.get(n).contains(a)) sistema.listas.get(n).add((Cancion)a); refrescarLista();})); p.add(botones,BorderLayout.SOUTH); return p;
    }
    private void elegirMp3(JButton boton)
    {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Añadir un MP3 a la biblioteca");
        selector.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Música MP3", "mp3"));
        selector.setAcceptAllFileFilterUsed(false);
        if (selector.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File archivo = selector.getSelectedFile();
        boton.setEnabled(false);
        boton.setText("IMPORTANDO...");
        new SwingWorker<Cancion, Void>() {
            protected Cancion doInBackground() throws Exception {
                return sistema.importarMp3(archivo.toPath());
            }
            protected void done() {
                boton.setText("AÑADIR MP3");
                boton.setEnabled(true);
                intentar(() -> {
                    Cancion nueva;
                    try { nueva = get(); }
                    catch (java.util.concurrent.ExecutionException ex) {
                        throw new Exception("No se pudo importar el MP3: " + ex.getCause().getMessage());
                    }
                    sistema.biblioteca.add(nueva);
                    buscar.setText("");
                    filtrar();
                    biblioteca.setSelectedValue(nueva, true);
                });
            }
        }.execute();
    }
    /** Actualiza la biblioteca visible según la búsqueda. */
    private void filtrar()
    {
        String q=buscar.getText().toLowerCase(Locale.ROOT); modelo.clear();
        for(Audio a:sistema.biblioteca) if((a.getTitulo()+" "+a.getAutor()+" "+(a instanceof Cancion?((Cancion)a).getGenero():"")).toLowerCase(Locale.ROOT).contains(q)) modelo.addElement(a);
    }
    /** Construye los controles de playlists. */
    private JPanel panelListas()
    {
        JPanel p=new JPanel(new BorderLayout()); JPanel cab=new JPanel(); cab.add(listas); cab.add(boton("NUEVA",()->{String n=JOptionPane.showInputDialog(this,"Nombre de la playlist"); if(n==null)return; n=n.trim(); if(n.isEmpty()||sistema.listas.containsKey(n)) throw new Exception("Nombre vacío o repetido"); sistema.listas.put(n,new ArrayList<>()); listas.addItem(n); listas.setSelectedItem(n);})); listas.addActionListener(e->refrescarLista()); p.add(cab,BorderLayout.NORTH); p.add(new JScrollPane(contenido));
        JPanel b=new JPanel(); b.add(boton("PLAY",()->{String n=(String)listas.getSelectedItem(); if(n==null)throw new Exception("Selecciona una playlist"); sistema.playlist(sistema.listas.get(n));})); b.add(boton("QUITAR",()->{String n=(String)listas.getSelectedItem(); if(n!=null) sistema.listas.get(n).removeAll(contenido.getSelectedValuesList()); refrescarLista();})); p.add(b,BorderLayout.SOUTH); return p;
    }
    /** Actualiza las canciones visibles de la playlist. */
    private void refrescarLista()
    {
        canciones.clear(); String n=(String)listas.getSelectedItem(); if(n!=null) for(Cancion c:sistema.listas.get(n)) canciones.addElement(c);
    }
    /** Construye los controles del ecualizador. */
    private JPanel panelEQ()
    {
        JPanel p=new JPanel(new BorderLayout()); JComboBox<Preset> combo=new JComboBox<>(presets); p.add(combo,BorderLayout.NORTH); JPanel bandas=new JPanel(new GridLayout(1,3)); JSlider[] sliders=new JSlider[3]; String[] nombres={"GRAVES","MEDIOS","AGUDOS"};
        for(int i=0;i<3;i++){ JPanel b=new JPanel(new BorderLayout()); sliders[i]=new JSlider(SwingConstants.VERTICAL,0,200,100); sliders[i].setEnabled(false); sliders[i].setMajorTickSpacing(50); sliders[i].setPaintTicks(true); sliders[i].setPaintLabels(true); b.add(sliders[i]); b.add(new JLabel(nombres[i],SwingConstants.CENTER),BorderLayout.SOUTH); bandas.add(b); }
        combo.addActionListener(e->intentar(()->{Preset pr=(Preset)combo.getSelectedItem(); sistema.ecualizar(pr); for(int i=0;i<3;i++) sliders[i].setValue((int)(100*pr.bandas()[i]));})); p.add(bandas); return p;
    }
    /** Construye los controles de reproducción. */
    private JPanel panelReproductor()
    {
        progreso.setToolTipText("Haz clic o arrastra para cambiar la posición");
        progreso.getAccessibleContext().setAccessibleName("Posición de reproducción");
        progreso.setUI(new javax.swing.plaf.basic.BasicSliderUI(progreso) {
            @Override
            public void scrollDueToClickInTrack(int direccion) {
                Point punto = progreso.getMousePosition();
                if (punto != null) progreso.setValue(valueForXPosition(punto.x));
            }
        });
        progreso.addChangeListener(e -> {
            if (!actualizandoProgreso && !progreso.getValueIsAdjusting())
                sistema.irA(sistema.duracion() * progreso.getValue() / progreso.getMaximum());
        });
        JPanel p=new JPanel(new BorderLayout(8,8)); p.setBorder(BorderFactory.createLineBorder(rosa,2)); JPanel centro=new JPanel(new BorderLayout()); portada.setVisible(false); portada.setPreferredSize(new Dimension(145,145)); portada.setForeground(rosa); p.add(portada,BorderLayout.WEST); titulo.setFont(new Font(Font.MONOSPACED,Font.BOLD,16)); centro.add(titulo,BorderLayout.NORTH); centro.add(onda); progreso.setForeground(rosa); progreso.setBackground(panel); JPanel abajo=new JPanel(new BorderLayout()); abajo.add(progreso); abajo.add(tiempo,BorderLayout.EAST); centro.add(abajo,BorderLayout.SOUTH); p.add(centro);
        JPanel botones=new JPanel(); botones.add(boton("|<<",()->sistema.anterior())); pausa.addActionListener(e->sistema.pausa()); botones.add(pausa); botones.add(boton(">>|",()->sistema.siguiente(true))); JComboBox<String> modo=new JComboBox<>(new String[]{"Normal","Aleatorio","Según duración"}); modo.addActionListener(e->sistema.modo((String)modo.getSelectedItem())); botones.add(modo);
        JLabel nivel = new JLabel("Volumen 100 %");
        JSlider volumen = new JSlider(0, 100, 100);
        volumen.setPreferredSize(new Dimension(110, 26));
        volumen.getAccessibleContext().setAccessibleName("Volumen");
        nivel.setLabelFor(volumen);
        volumen.addChangeListener(e -> {
            sistema.ajustarVolumen(volumen.getValue());
            nivel.setText("Volumen " + volumen.getValue() + " %");
        });
        botones.add(nivel);
        botones.add(volumen);
        p.add(botones,BorderLayout.SOUTH); return p;
    }
    /** Formatea la posición como minutos y segundos. */
    private String reloj(long us){long s=us/1000000; return String.format("%02d:%02d",s/60,s%60);}
    /** Actualiza el estado de reproducción. */
    private void actualizar()
    {
        intentar(()->sistema.actualizar()); Audio a=sistema.actual;
        if (a != mostrado || versionMostrada != sistema.versionAudio) {
            boolean cambioCancion = a != mostrado;
            mostrado = a;
            versionMostrada = sistema.versionAudio;
            onda.valores.clear();
            if (cambioCancion) {
                portada.setIcon(null);
                if (a != null) {
                    titulo.setText(a.toString());
                    if (!a.getPortada().isBlank()) {
                        try {
                            var imagen = ImageIO.read(new File(a.getPortada()));
                            if (imagen != null) {
                                double escala = 140.0 / Math.max(imagen.getWidth(), imagen.getHeight());
                                portada.setIcon(new ImageIcon(imagen.getScaledInstance(
                                    Math.max(1, (int)(imagen.getWidth() * escala)),
                                    Math.max(1, (int)(imagen.getHeight() * escala)), Image.SCALE_SMOOTH)));
                            }
                        } catch (java.io.IOException ignorada) { }
                    }
                }
                portada.setVisible(portada.getIcon() != null);
            }
        }
        long pos=sistema.posicion(), dur=sistema.duracion(); progreso.setEnabled(dur > 0);
        if (progreso.getValueIsAdjusting()) {
            pos = dur * progreso.getValue() / progreso.getMaximum();
        } else {
            actualizandoProgreso = true;
            progreso.setValue(dur == 0 ? 0 : (int)(progreso.getMaximum() * pos / dur));
            actualizandoProgreso = false;
        }
        tiempo.setText(reloj(pos)+" / "+reloj(dur)); pausa.setText(sistema.activo()?"PAUSAR":"REANUDAR");
        if(sistema.activo()){onda.valores.add(sistema.db()); if(onda.valores.size()>63)onda.valores.remove(0);} onda.repaint(); wrapped.setText(sistema.estadisticas());
    }
    /** Dibuja los últimos cinco segundos de niveles RMS. */
    private class Onda extends JPanel
    {
        final ArrayList<Double> valores=new ArrayList<>();
        Onda(){setPreferredSize(new Dimension(380,100)); setBackground(new Color(10,12,27));}
        /** Dibuja la representación gráfica del audio. */
        protected void paintComponent(Graphics g)
        {
            super.paintComponent(g); int w=getWidth(),h=getHeight(); g.setColor(panel); for(int i=0;i<4;i++)g.drawLine(0,i*h/3,w,i*h/3); g.setColor(cyan);
            for(int i=1;i<valores.size();i++){int x1=(i-1)*w/62,x2=i*w/62; int y1=(int)(-valores.get(i-1)/60*(h-1)),y2=(int)(-valores.get(i)/60*(h-1));g.drawLine(x1,y1,x2,y2);} g.setColor(rosa);g.drawString("dBFS  /  5s",8,14);
        }
    }
}
