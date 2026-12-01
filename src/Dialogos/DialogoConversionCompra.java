package Dialogos;
import model.*;import services.*;import Dao.*;import javax.swing.*;import java.awt.*;import java.math.*;
final class DialogoConversionCompra {
 static BigDecimal revisar(Component owner,FacturaPdf.Linea l,Producto p)throws Exception{
 if(p.getUnidadVenta()==null)throw new IllegalArgumentException("Configure primero la unidad de stock del producto en el catálogo.");
 String u=PresentacionPdf.normalizar(p.getUnidadVenta().getCodigo());BigDecimal propuesta=PresentacionPdf.factorPara(l.unidad,l.descripcion,u);
 JPanel panel=new JPanel(new GridLayout(0,1,5,5));JTextArea desc=new JTextArea(l.descripcion+"\nProducto: "+p.getNombre());desc.setEditable(false);desc.setLineWrap(true);desc.setWrapStyleWord(true);panel.add(desc);
 panel.add(new JLabel("Factura: "+l.cantidad+" "+l.unidad+" | Stock: "+u));
 var existentes=new ProductoPresentacionDao().listarActivasPorProducto(p.getIdProducto());JComboBox<String> opciones=new JComboBox<>();opciones.addItem("Ingresar contenido de esta factura");for(var x:existentes)opciones.addItem(x.getUnidadCompra().getCodigo()+" x "+x.getFactorConversion());panel.add(new JLabel("Presentaciones existentes (referencia)"));panel.add(opciones);
 JTextField factor=new JTextField(propuesta==null?"":propuesta.stripTrailingZeros().toPlainString());panel.add(new JLabel("Contenido TOTAL por "+l.unidad+" en "+u));panel.add(factor);JLabel preview=new JLabel();panel.add(preview);
 Runnable refresh=()->{try{var f=DialogoAsistentePrecios.n(factor.getText());var stock=l.cantidad.multiply(f);preview.setText(stock.signum()>0?"Ingreso: "+stock.stripTrailingZeros().toPlainString()+" "+u+" | Costo base: $ "+l.importe.divide(stock,2,RoundingMode.HALF_UP):"Ingrese contenido positivo");}catch(Exception e){preview.setText("Complete el contenido de la presentación");}};
 factor.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){public void insertUpdate(javax.swing.event.DocumentEvent e){refresh.run();}public void removeUpdate(javax.swing.event.DocumentEvent e){refresh.run();}public void changedUpdate(javax.swing.event.DocumentEvent e){refresh.run();}});opciones.addActionListener(e->{int i=opciones.getSelectedIndex()-1;if(i>=0){var x=existentes.get(i);if(PresentacionPdf.normalizar(x.getUnidadCompra().getCodigo()).equals(PresentacionPdf.normalizar(l.unidad)))factor.setText(x.getFactorConversion().toPlainString());}});refresh.run();
 JCheckBox check=new JCheckBox("Verifiqué contenido y unidad de stock de esta factura");panel.add(check);panel.add(new JLabel("Se conserva la presentación habitual. No ingresa stock todavía."));panel.setPreferredSize(new Dimension(620,370));
 while(RecepcionUI.confirmar(owner,panel,"Configurar presentación de compra",JOptionPane.OK_CANCEL_OPTION)==0){try{var f=DialogoAsistentePrecios.n(factor.getText()).setScale(3,RoundingMode.UNNECESSARY);if(!check.isSelected()||f.signum()<=0)throw new IllegalArgumentException("Confirme un contenido positivo y verificado");return f;}catch(Exception e){RecepcionUI.mensaje(owner,e.getMessage());}}return null;
 }
}
