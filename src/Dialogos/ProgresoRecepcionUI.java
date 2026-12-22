package Dialogos;
import services.ProgresoRecepcion;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

/** Solo informa progreso real de la etapa; el 100% de las filas no equivale al commit. */
final class ProgresoRecepcionUI extends JDialog implements ProgresoRecepcion {
 private record Estado(String fase,int hechos,int total){}
 private final AtomicReference<Estado> estado=new AtomicReference<>();
 private final JLabel fase=RecepcionVisual.label("",17,Font.BOLD,RecepcionVisual.INK),
   detalle=RecepcionVisual.label("",13,Font.PLAIN,RecepcionVisual.MUTED),
   tiempo=RecepcionVisual.label("",13,Font.BOLD,RecepcionVisual.MUTED),
   porcentaje=RecepcionVisual.label("",23,Font.BOLD,RecepcionVisual.TEAL);
 private final JProgressBar barra=new JProgressBar();
 private final long inicio=System.nanoTime();
 private long inicioFase=inicio;private String faseAnterior;
 private final Timer timer;
 ProgresoRecepcionUI(Window owner,String mensaje){
  super(owner,"Serena Soft | Operación en proceso",ModalityType.MODELESS);
  RecepcionVisual.icono(this);setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);setResizable(false);
  JPanel root=new JPanel(new BorderLayout(0,0));root.setBackground(RecepcionVisual.BG);
  JPanel header=RecepcionVisual.vertical();header.setOpaque(true);header.setBackground(RecepcionVisual.NAVY);header.setBorder(BorderFactory.createEmptyBorder(18,24,18,24));
  RecepcionVisual.item(header,RecepcionVisual.label("SERENA SOFT",13,Font.BOLD,new Color(150,218,211)));
  header.add(Box.createVerticalStrut(5));RecepcionVisual.item(header,RecepcionVisual.label("Procesando recepción",25,Font.BOLD,Color.WHITE));root.add(header,BorderLayout.NORTH);
  JPanel content=RecepcionVisual.vertical();content.setBorder(BorderFactory.createEmptyBorder(20,24,20,24));
  JPanel info=new JPanel(new BorderLayout(10,0));info.setOpaque(false);info.add(fase);info.add(porcentaje,BorderLayout.EAST);RecepcionVisual.item(content,info);
  content.add(Box.createVerticalStrut(14));barra.setForeground(RecepcionVisual.TEAL);barra.setBackground(new Color(222,232,239));barra.setBorderPainted(false);barra.setPreferredSize(new Dimension(494,12));barra.setMaximumSize(new Dimension(Integer.MAX_VALUE,12));barra.getAccessibleContext().setAccessibleName("Progreso de la etapa");RecepcionVisual.item(content,barra);
  content.add(Box.createVerticalStrut(9));RecepcionVisual.item(content,detalle);content.add(Box.createVerticalStrut(15));RecepcionVisual.item(content,tiempo);
  content.add(Box.createVerticalStrut(15));JPanel note=RecepcionVisual.card(RecepcionVisual.MINT);JTextArea nota=RecepcionVisual.text("No cierres Serena Soft. Esperá la confirmación de la operación.",42);nota.setRows(2);note.add(nota);RecepcionVisual.item(content,note);root.add(content,BorderLayout.CENTER);setContentPane(root);
  actualizar(mensaje,0,0);pintar();timer=new Timer(150,e->pintar());timer.start();pack();setMinimumSize(new Dimension(550,325));setSize(Math.max(550,getWidth()),Math.max(325,getHeight()));setLocationRelativeTo(owner);
 }
 public synchronized void actualizar(String f,int n,int t){if(!f.equals(faseAnterior)){registrarFase();faseAnterior=f;inicioFase=System.nanoTime();}estado.set(new Estado(f,n,t));}
 private synchronized void registrarFase(){if(faseAnterior!=null)System.out.println("[PDF RC58] "+faseAnterior+": "+((System.nanoTime()-inicioFase)/1_000_000)+" ms");}
 private void pintar(){Estado e=estado.get();fase.setText(e.fase());barra.setIndeterminate(e.total()<=0);if(e.total()>0){int n=Math.max(0,Math.min(e.total(),e.hechos()));barra.setMaximum(e.total());barra.setValue(n);porcentaje.setText(Math.round(100.0*n/e.total())+"%");detalle.setText(n+" / "+e.total()+" de esta etapa · todavía sin confirmar");}else{porcentaje.setText(" ");detalle.setText("En proceso…");}
  long s=(System.nanoTime()-inicio)/1_000_000_000;tiempo.setText(String.format("Tiempo transcurrido  %02d:%02d",s/60,s%60));}
 @Override public void dispose(){if(timer!=null)timer.stop();registrarFase();super.dispose();}
}
