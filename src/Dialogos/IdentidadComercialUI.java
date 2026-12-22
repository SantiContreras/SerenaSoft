package Dialogos;
import model.FacturaPdf;
import services.IdentificacionComercialService;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.util.ArrayList;
final class IdentidadComercialUI {
 private static final Color AZUL=new Color(39,76,96), VERDE=new Color(13,119,82), FONDO=new Color(243,247,251);
 private static final String[] ROLES={"UNIDAD","PRESENTACION","REFERENCIA"};
 private static String texto(Object v){return switch(String.valueOf(v)){case "UNIDAD"->"Producto individual";case "PRESENTACION"->"Caja / pack completo";case "REFERENCIA"->"Solo código proveedor";default->String.valueOf(v);};}
 private static boolean conflicto(FacturaPdf.Linea l){return l.producto!=null && l.producto.getCodigoBarra()!=null && IdentificacionComercialService.gtin(l.producto.getCodigoBarra()) && !l.codigo.equals(l.producto.getCodigoBarra());}
 private static JButton boton(String s,Color c){return RecepcionUI.boton(s,c);}
 private static String stock(FacturaPdf.Linea l){return l.producto!=null&&l.producto.getUnidadVenta()!=null?services.PresentacionPdf.normalizar(l.producto.getUnidadVenta().getCodigo()):services.PresentacionPdf.detectar(l.unidad,l.descripcion).unidad();}
 private static String firma(FacturaPdf.Linea l){return l.producto==null?"":l.producto.getIdProducto()+"|"+l.codigo+"|"+l.unidad+"|"+stock(l)+"|"+(l.factor==null?"":l.factor.stripTrailingZeros().toPlainString())+"|"+l.rolCodigo+"|"+l.producto.getCodigoBarra();}
 static void marcarConfirmado(FacturaPdf.Linea l){l.confirmacionRolCodigo=firma(l);}
 static boolean revisar(Component parent, java.util.List<FacturaPdf.Linea> lineas){return revisar(parent,lineas,java.util.Map.of(),java.util.Map.of());}
 static boolean revisar(Component parent, java.util.List<FacturaPdf.Linea> lineas,java.util.Map<FacturaPdf.Linea,String> stocks,java.util.Map<FacturaPdf.Linea,java.math.BigDecimal> factores){
 var filas=new ArrayList<FacturaPdf.Linea>();
 var m=new DefaultTableModel(new String[]{"Código de factura","Producto","Compra","Código actual","¿Dónde está el código?"},0){public boolean isCellEditable(int r,int c){return c==4;}};
 for(var l:lineas){
 String un=stocks.getOrDefault(l,stock(l));java.math.BigDecimal factor=factores.getOrDefault(l,l.factor);
 if(!IdentificacionComercialService.gtin(l.codigo)||!"UN".equals(un)){l.rolCodigo="REFERENCIA";marcarConfirmado(l);continue;}
 if(l.producto!=null&&l.codigo.equals(l.producto.getCodigoBarra())&&l.codigo.length()!=14){l.rolCodigo="UNIDAD";marcarConfirmado(l);continue;}
 if(l.producto!=null&&!l.confirmacionRolCodigo.isBlank()&&l.confirmacionRolCodigo.equals(firma(l))&&IdentificacionComercialService.rolPermitido(l,un,factor,l.rolCodigo)&&!(conflicto(l)&&"UNIDAD".equals(l.rolCodigo)))continue;
 // Recompra: sin evidencia adicional no cambiar códigos de venta. Mantener referencia.
 if(l.producto!=null&&l.producto.getIdProducto()>0){l.rolCodigo="REFERENCIA";marcarConfirmado(l);continue;}
 String propuesta=IdentificacionComercialService.sugerir(l,un);
 if(!IdentificacionComercialService.rolPermitido(l,un,factor,propuesta)||(conflicto(l)&&"UNIDAD".equals(propuesta)))propuesta="REFERENCIA";
 filas.add(l);m.addRow(new Object[]{l.codigo,l.descripcion,l.unidad,l.producto==null?"Nuevo":l.producto.getCodigoBarra(),propuesta});}
 if(filas.isEmpty())return true;
 JDialog d=new JDialog(SwingUtilities.getWindowAncestor(parent),"Serena Soft | Revisar códigos de productos",Dialog.ModalityType.APPLICATION_MODAL);RecepcionVisual.icono(d);
 d.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
 JPanel p=new JPanel(new BorderLayout(0,10));p.setBackground(FONDO);p.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));d.setContentPane(p);
 JPanel top=new JPanel();top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));top.setBackground(AZUL);top.setBorder(BorderFactory.createEmptyBorder(14,16,14,16));
 JLabel titulo=new JLabel("Identificación de productos");titulo.setFont(new Font("SansSerif",Font.BOLD,22));titulo.setForeground(Color.WHITE);top.add(titulo);
 JLabel subt=new JLabel(filas.size()+" códigos por verificar (los pesables usan referencia del proveedor)");subt.setForeground(Color.WHITE);subt.setFont(new Font("SansSerif",Font.PLAIN,14));top.add(subt);p.add(top,BorderLayout.NORTH);
 JTable t=new JTable(m);t.setFillsViewportHeight(true);t.setRowHeight(40);t.setFont(new Font("SansSerif",Font.PLAIN,13));t.setShowGrid(false);t.setIntercellSpacing(new Dimension(0,0));t.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);t.setSelectionBackground(new Color(207,226,250));t.setSelectionForeground(AZUL);t.getTableHeader().setReorderingAllowed(false);t.getTableHeader().setPreferredSize(new Dimension(0,34));
 t.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable a,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(a,v,s,f,r,c);setBackground(AZUL);setForeground(Color.WHITE);setFont(new Font("SansSerif",Font.BOLD,12));setBorder(BorderFactory.createEmptyBorder(0,8,0,4));return this;}});
 t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable a,Object v,boolean s,boolean f,int r,int c){super.getTableCellRendererComponent(a,c==4?texto(v):v,s,f,r,c);setBorder(BorderFactory.createEmptyBorder(0,8,0,6));setToolTipText(c==4?texto(v):String.valueOf(v));if(!s){setBackground(c==4?(conflicto(filas.get(a.convertRowIndexToModel(r)))?new Color(255,239,208):new Color(229,242,234)):r%2==0?Color.WHITE:FONDO);setForeground(c==4?VERDE:AZUL);}return this;}});
 int[] widths={145,390,80,130,205};for(int i=0;i<widths.length;i++)t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
 JComboBox<String> combo=new JComboBox<>(ROLES);combo.setRenderer(new DefaultListCellRenderer(){public Component getListCellRendererComponent(JList<?> a,Object v,int i,boolean s,boolean f){return super.getListCellRendererComponent(a,texto(v),i,s,f);}});t.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(combo));
 JPanel centro=new JPanel(new BorderLayout(0,8));centro.setOpaque(false);JLabel ayuda=new JLabel("<html><b>Si el producto ya tiene otro código de barras, conservamos el actual y proponemos una referencia del proveedor.</b><br>Dejá la propuesta si coincide con el envase real. Individual: código de la unidad vendida. Caja/pack: código del embalaje completo. Referencia: no cambia el código de venta.</html>");ayuda.setForeground(AZUL);centro.add(ayuda,BorderLayout.NORTH);centro.add(new JScrollPane(t),BorderLayout.CENTER);p.add(centro,BorderLayout.CENTER);
 JPanel abajo=new JPanel();abajo.setLayout(new BoxLayout(abajo,BoxLayout.Y_AXIS));abajo.setOpaque(false);
 JPanel acciones=new JPanel(new FlowLayout(FlowLayout.LEFT,6,4));acciones.setOpaque(false);acciones.add(new JLabel("Cambiar filas seleccionadas:"));for(String rol:ROLES){JButton b=boton(texto(rol),AZUL);acciones.add(b);b.addActionListener(e->{if(t.isEditing()&&!t.getCellEditor().stopCellEditing())return;if(t.getSelectedRowCount()==0){RecepcionUI.mensaje(d,"Seleccioná uno o más artículos de la tabla.");return;}for(int r:t.getSelectedRows()){int i=t.convertRowIndexToModel(r);var l=filas.get(i);if(IdentificacionComercialService.rolPermitido(l,stocks.getOrDefault(l,stock(l)),factores.getOrDefault(l,l.factor),rol)&&!(conflicto(l)&&"UNIDAD".equals(rol)))m.setValueAt(rol,i,4);}});}abajo.add(acciones);
 JLabel resumen=new JLabel();Runnable actualizar=()->{int u=0,c=0,ref=0;for(int i=0;i<m.getRowCount();i++){switch(String.valueOf(m.getValueAt(i,4))){case "UNIDAD"->u++;case "PRESENTACION"->c++;default->ref++;}}resumen.setText("Propuestas: "+u+" individuales  |  "+c+" cajas / packs  |  "+ref+" referencias");};actualizar.run();m.addTableModelListener(e->actualizar.run());abajo.add(resumen);
 JCheckBox revisado=new JCheckBox("Verifiqué identidad, códigos y presentaciones.");revisado.setOpaque(false);abajo.add(revisado);JPanel pie=new JPanel(new FlowLayout(FlowLayout.RIGHT));pie.setOpaque(false);JButton volver=boton("Volver",new Color(100,116,139)), aceptar=boton("Confirmar códigos y continuar",VERDE);aceptar.setEnabled(false);revisado.addActionListener(e->aceptar.setEnabled(revisado.isSelected()));m.addTableModelListener(e->{revisado.setSelected(false);aceptar.setEnabled(false);});t.putClientProperty("terminateEditOnFocusLost",true);pie.add(volver);pie.add(aceptar);abajo.add(pie);p.add(abajo,BorderLayout.SOUTH);
 boolean[] confirmado={false};volver.addActionListener(e->d.dispose());aceptar.addActionListener(e->{if(t.isEditing()&&!t.getCellEditor().stopCellEditing())return;if(!revisado.isSelected())return;for(int i=0;i<filas.size();i++){var l=filas.get(i);String rol=m.getValueAt(i,4).toString();if(!IdentificacionComercialService.rolPermitido(l,stocks.getOrDefault(l,stock(l)),factores.getOrDefault(l,l.factor),rol)||(conflicto(l)&&"UNIDAD".equals(rol))){t.changeSelection(i,4,false,false);RecepcionUI.mensaje(d,"Código incompatible: "+l.descripcion+". Elegí caja/pack solo si el factor es mayor a 1, o referencia del proveedor. No se reemplaza un código individual válido.");return;}}for(int i=0;i<filas.size();i++){var l=filas.get(i);l.rolCodigo=m.getValueAt(i,4).toString();marcarConfirmado(l);}confirmado[0]=true;d.dispose();});
 d.getRootPane().registerKeyboardAction(e->d.dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);d.getRootPane().setDefaultButton(aceptar);Rectangle area=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();d.setSize(Math.min(1160,area.width-30),Math.min(650,area.height-30));d.setLocationRelativeTo(parent);RecepcionUI.estilo(p);d.setVisible(true);return confirmado[0];
 }
}
