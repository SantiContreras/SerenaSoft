package Dialogos;
import services.ProgresoRecepcion;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;
/** Diálogo modal no cancelable. La barra sólo mide la fase reportada por el proceso. */
final class ProgresoRecepcionUI extends JDialog implements ProgresoRecepcion {
 private record Estado(String fase,int hechos,int total){}
 private final AtomicReference<Estado> estado=new AtomicReference<>();
 private final JLabel fase=new JLabel(),detalle=new JLabel(),tiempo=new JLabel();
 private final JProgressBar barra=new JProgressBar();
 private final long inicio=System.nanoTime();
 private long inicioFase=inicio;private String faseAnterior;
 private final Timer timer;
 ProgresoRecepcionUI(Window owner,String mensaje){
  super(owner,"Serena Soft | Operación en proceso",ModalityType.MODELESS);
  setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
  JPanel p=new JPanel(new BorderLayout(8,12));p.setBorder(BorderFactory.createEmptyBorder(16,18,16,18));
  JLabel titulo=new JLabel("Procesando recepción");titulo.setFont(titulo.getFont().deriveFont(Font.BOLD,20f));p.add(titulo,BorderLayout.NORTH);
  JPanel centro=new JPanel(new GridLayout(0,1,4,8));centro.add(fase);centro.add(barra);centro.add(detalle);centro.add(tiempo);centro.add(new JLabel("No cierres el sistema. Esperá a que finalice la operación."));p.add(centro);setContentPane(p);
  actualizar(mensaje,0,0);pintar();timer=new Timer(150,e->pintar());timer.start();
  setSize(520,240);setLocationRelativeTo(owner);
 }
 public synchronized void actualizar(String f,int n,int t){if(!f.equals(faseAnterior)){registrarFase();faseAnterior=f;inicioFase=System.nanoTime();}estado.set(new Estado(f,n,t));}
 private synchronized void registrarFase(){if(faseAnterior!=null)System.out.println("[PDF RC56] "+faseAnterior+": "+((System.nanoTime()-inicioFase)/1_000_000)+" ms");}
 private void pintar(){Estado e=estado.get();fase.setText(e.fase());barra.setIndeterminate(e.total()<=0);barra.setStringPainted(e.total()>0);if(e.total()>0){barra.setMaximum(e.total());barra.setValue(Math.min(e.total(),e.hechos()));detalle.setText(e.hechos()+" / "+e.total()+" de esta etapa (aún sin confirmar)");}else detalle.setText("Procesando…");
 long s=(System.nanoTime()-inicio)/1_000_000_000;tiempo.setText(String.format("Tiempo transcurrido: %02d:%02d",s/60,s%60));}
 @Override public void dispose(){timer.stop();registrarFase();super.dispose();}
}
