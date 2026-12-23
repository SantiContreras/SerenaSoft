package Dialogos;
import java.awt.*;
import javax.swing.*;
public class DialogoPromociones extends JDialog{
 public DialogoPromociones(Window owner){
  super(owner,"Promociones 2 × 1 · Serena Soft",ModalityType.APPLICATION_MODAL);
  setIconImages(util.ConfiguracionVisual.iconosVentana());setDefaultCloseOperation(DISPOSE_ON_CLOSE);
  setContentPane(new PanelPromociones(PanelPromociones::consultar,this::dispose));
  Rectangle r=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
  setSize(Math.min(1030,r.width-30),Math.min(665,r.height-30));setMinimumSize(new Dimension(820,610));setLocationRelativeTo(owner);
 }
}
