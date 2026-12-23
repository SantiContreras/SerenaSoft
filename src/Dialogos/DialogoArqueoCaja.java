package Dialogos;
import java.awt.Window;
import javax.swing.JDialog;
import util.CajaVisual;
public class DialogoArqueoCaja extends JDialog{
 private final PanelConteoCaja p;
 public DialogoArqueoCaja(Window parent,String usuario,double efectivoEsperado,double totalTarjeta,double totalTransferencia,double totalMercadoPago){
  super(parent,"Arqueo de caja · Serena Soft",ModalityType.APPLICATION_MODAL);
  p=new PanelConteoCaja(false,usuario,0,0,0,0,efectivoEsperado,totalTarjeta,totalTransferencia,totalMercadoPago,this::dispose,PanelConteoCaja::confirmarReal);
  CajaVisual.instalar(this,p,940,650,parent);
  javax.swing.SwingUtilities.invokeLater(()->p.contado.requestFocusInWindow());
 }
 public DialogoArqueoCaja(Window parent,String usuario,double efectivoEsperado){this(parent,usuario,efectivoEsperado,0,0,0);}
 public boolean isConfirmado(){return p.confirmado;}
 public double getEfectivoEsperado(){return p.esperado;}
 public double getEfectivoContado(){return p.efectivoContado;}
 public double getDiferencia(){return p.diferencia;}
 public String getUsuario(){return p.usuario;}
 public String getObservaciones(){return p.observaciones.getText().trim();}
 public String getFecha(){return p.fecha;}
 public String getHora(){return p.hora;}
 public String getEstadoArqueo(){return p.resultado();}
}
