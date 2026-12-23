package Dialogos;
import java.awt.Window;
import javax.swing.JDialog;
import util.CajaVisual;
import services.CajaService;
public class DialogoCerrarCaja extends JDialog{
 private final PanelConteoCaja p;
 public DialogoCerrarCaja(Window parent,String usuario,double saldoInicial,double ventasEfectivo,double ingresosEfectivo,double egresosEfectivo,double tarjeta,double transferencia,double mercadoPago){
  super(parent,"Cierre de caja · Serena Soft",ModalityType.APPLICATION_MODAL);
  p=new PanelConteoCaja(true,usuario,saldoInicial,ventasEfectivo,ingresosEfectivo,egresosEfectivo,saldoInicial+ventasEfectivo+ingresosEfectivo-egresosEfectivo,tarjeta,transferencia,mercadoPago,this::dispose,PanelConteoCaja::confirmarReal);
  CajaVisual.instalar(this,p,1010,650,parent);
  javax.swing.SwingUtilities.invokeLater(()->p.contado.requestFocusInWindow());
 }
 public void setResumenFinanciero(CajaService.Resumen r){p.setResumenFinanciero(r);}
 public boolean isConfirmado(){return p.confirmado;}
 public double getSaldoInicial(){return p.inicial;}
 public double getVentasEfectivo(){return p.ventas;}
 public double getIngresosEfectivo(){return p.ingresos;}
 public double getEgresosEfectivo(){return p.egresos;}
 public double getEfectivoEsperado(){return p.esperado;}
 public double getEfectivoContado(){return p.efectivoContado;}
 public double getDiferencia(){return p.diferencia;}
 public double getTarjeta(){return p.tarjeta;}
 public double getTransferencia(){return p.transferencia;}
 public double getMercadoPago(){return p.mp;}
 public String getEstadoCierre(){return "EXACTA".equals(p.resultado())?"CAJA EXACTA":p.resultado();}
 public String getUsuario(){return p.usuario;}
 public String getObservaciones(){return p.observaciones.getText().trim();}
 public String getFecha(){return p.fecha;}
 public String getHora(){return p.hora;}
}
