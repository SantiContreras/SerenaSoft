package Dialogos;

import services.*;
import javax.swing.*;
import javax.swing.table.*;
import javax.swing.event.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Revisión única, distingue sugerencia, dato faltante y decisión explícita. */
final class ClasificacionCatalogoUI {
 static final Color NAVY=new Color(40,79,115), GREEN=new Color(10,119,106), AMBER=new Color(255,234,194);
 record Entrada(String descripcion,String nombre,String actual,String stock,String presentacion,ClasificacionCatalogo.Datos datos){}
 record Resultado(String nombre,ClasificacionCatalogo.Datos datos){}
 static String canon(String s,List<ClasificacionCatalogo.Opcion> lista){return lista.stream().filter(x->ClasificacionCatalogo.normal(x.nombre()).equals(ClasificacionCatalogo.normal(s))).map(ClasificacionCatalogo.Opcion::nombre).findFirst().orElse(s);}
 static String rubro(String cat,List<ClasificacionCatalogo.Opcion> cats,List<ClasificacionCatalogo.Opcion> rubros){
  for(var x:cats)if(ClasificacionCatalogo.normal(x.nombre()).equals(ClasificacionCatalogo.normal(cat)))return rubros.stream().filter(y->Objects.equals(x.rubro(),y.id())).map(ClasificacionCatalogo.Opcion::nombre).findFirst().orElse("");
  return canon(ClasificacionCatalogo.rubroSugerido(cat),rubros);
 }
 static List<Resultado> revisar(Component owner,List<Entrada> entradas,boolean existentes)throws java.sql.SQLException{
  if(entradas.isEmpty())return List.of();
  var marcas=ClasificacionCatalogo.opciones("marca");var cats=ClasificacionCatalogo.opciones("categoria");var rubros=ClasificacionCatalogo.opciones("rubro");
  DefaultTableModel m=new DefaultTableModel(new String[]{"Descripción original del PDF","Nombre comercial","Presentación","Marca","Categoría","Rubro","Estado"},0){
   public boolean isCellEditable(int r,int c){return c==1||(c>=3&&c<=5);}
   public Object getValueAt(int r,int c){if(c==6)return estado(this,r);return super.getValueAt(r,c);}
   public void setValueAt(Object v,int r,int c){super.setValueAt(v==null?"":v.toString().trim(),r,c);if(c==4){String cat=canon(String.valueOf(v).trim(),cats);super.setValueAt(cat,r,4);super.setValueAt(rubro(cat,cats,rubros),r,5);}fireTableCellUpdated(r,6);}
  };
  for(var e:entradas){
   var d=e.datos();String marca=d==null?"":d.marca(), cat=d==null?"":d.categoria(), r=d==null?"":d.rubro();
   if(ClasificacionCatalogo.marcaPendiente(marca))marca=ClasificacionCatalogo.marcaSugerida(e.nombre()+" "+e.descripcion(),marcas);
   if(ClasificacionCatalogo.clasificacionPendiente(cat))cat=canon(ClasificacionCatalogo.categoriaSugerida(e.nombre()),cats);
   if(ClasificacionCatalogo.clasificacionPendiente(cat))cat="";
   if(ClasificacionCatalogo.clasificacionPendiente(r)){r=rubro(cat,cats,rubros);if(ClasificacionCatalogo.clasificacionPendiente(r))r="";}
   m.addRow(new Object[]{e.descripcion(),e.nombre(),e.presentacion(),canon(marca,marcas),cat,r,""});
  }
  JTable t=new JTable(m){public String getToolTipText(java.awt.event.MouseEvent e){int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());if(r<0||c<0)return null;return c==1&&existentes?"Nombre anterior: "+entradas.get(convertRowIndexToModel(r)).actual()+" | Propuesta: "+getValueAt(r,c):String.valueOf(getValueAt(r,c));}};
  t.setFont(new Font("Segoe UI",Font.PLAIN,13));t.setRowHeight(34);t.setAutoCreateRowSorter(true);t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);t.putClientProperty("terminateEditOnFocusLost",true);t.getTableHeader().setReorderingAllowed(false);t.getTableHeader().setPreferredSize(new Dimension(0,36));
  int[] widths={225,260,90,125,125,115,85};for(int i=0;i<widths.length;i++)t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
  t.getTableHeader().setDefaultRenderer((table,value,sel,focus,row,col)->{JLabel l=new JLabel("  "+value);l.setOpaque(true);l.setBackground(NAVY);l.setForeground(Color.WHITE);l.setFont(t.getFont().deriveFont(Font.BOLD));return l;});
  t.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){public Component getTableCellRendererComponent(JTable a,Object v,boolean sel,boolean focus,int r,int c){super.getTableCellRendererComponent(a,v,sel,focus,r,c);boolean falta=v==null||v.toString().isBlank()||"Marca pendiente".equals(v)||"Sin clasificar".equals(v);setBorder(BorderFactory.createEmptyBorder(0,7,0,5));setText(v==null||v.toString().isBlank()?"Completar":v.toString());setBackground(sel?new Color(213,231,247):falta&&c>=3?AMBER:m.isCellEditable(a.convertRowIndexToModel(r),c)?new Color(236,245,251):r%2==0?Color.WHITE:new Color(246,248,251));setForeground(falta?new Color(132,81,19):NAVY);return this;}});
  // Editores con opciones existentes y posibilidad de registrar un nombre nuevo.
  var listas=List.of(marcas,cats,rubros);
  for(int i=3;i<=5;i++){JComboBox<String> box=new JComboBox<>(listas.get(i-3).stream().map(ClasificacionCatalogo.Opcion::nombre).toArray(String[]::new));box.setEditable(true);box.setMaximumRowCount(12);t.getColumnModel().getColumn(i).setCellEditor(new DefaultCellEditor(box));}
  JPanel root=new JPanel(new BorderLayout(8,8));root.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));root.setBackground(new Color(245,248,251));
  JPanel top=new JPanel(new BorderLayout(4,6));JLabel h=new JLabel(existentes?"Revisar fichas existentes":"Revisar nombre, marca y clasificación");h.setOpaque(true);h.setBackground(NAVY);h.setForeground(Color.WHITE);h.setFont(new Font("Segoe UI",Font.BOLD,18));h.setBorder(BorderFactory.createEmptyBorder(12,12,12,12));
  JPanel filtros=new JPanel(new FlowLayout(FlowLayout.LEFT));JTextField buscar=new JTextField(15);JCheckBox solo=new JCheckBox("Solo pendientes");JLabel cuenta=new JLabel();filtros.add(cuenta);filtros.add(new JLabel("Buscar"));filtros.add(buscar);filtros.add(solo);top.add(filtros,BorderLayout.CENTER);
  JLabel ayuda=new JLabel("Celeste: editable. Naranja: dato pendiente. Confirmá marcas según el envase; no se inventan.");top.add(ayuda,BorderLayout.SOUTH);root.add(top,BorderLayout.NORTH);root.add(new JScrollPane(t));
  JPanel bottom=new JPanel(new BorderLayout());JPanel acciones=new JPanel(new FlowLayout(FlowLayout.LEFT));JButton sin=new JButton("Sin marca (selección)"),pend=new JButton("Dejar pendientes seleccionados");acciones.add(sin);acciones.add(pend);bottom.add(acciones,BorderLayout.NORTH);
  sin.addActionListener(e->{if(!fin(t))return;for(int r:java.util.Arrays.stream(t.getSelectedRows()).map(t::convertRowIndexToModel).toArray()){m.setValueAt("Sin marca verificada",r,3);}});
  pend.addActionListener(e->{if(!fin(t))return;for(int r:java.util.Arrays.stream(t.getSelectedRows()).map(t::convertRowIndexToModel).toArray()){if(text(m,r,3).isBlank())m.setValueAt(ClasificacionCatalogo.MARCA_PENDIENTE,r,3);if(text(m,r,4).isBlank())m.setValueAt("Sin clasificar",r,4);if(text(m,r,5).isBlank())m.setValueAt("Sin clasificar",r,5);}});
  JCheckBox ok=new JCheckBox(existentes?"Verifiqué y autorizo actualizar estas fichas sin ingresar stock.":"Verifiqué los nombres, marcas sugeridas y datos pendientes.");bottom.add(ok,BorderLayout.CENTER);root.add(bottom,BorderLayout.SOUTH);
  @SuppressWarnings("unchecked") var sorter=(TableRowSorter<DefaultTableModel>)t.getRowSorter();
  Runnable filtrar=()->{String q=ClasificacionCatalogo.normal(buscar.getText());sorter.setRowFilter(new RowFilter<DefaultTableModel,Integer>(){public boolean include(Entry<? extends DefaultTableModel,? extends Integer> e){if(solo.isSelected()&&estado(m,e.getIdentifier()).equals("Completo"))return false;for(int c=0;c<6;c++)if(ClasificacionCatalogo.normal(e.getStringValue(c)).contains(q))return true;return false;}});};
  Runnable contar=()->{int n=0;for(int r=0;r<m.getRowCount();r++)if(!estado(m,r).equals("Completo"))n++;cuenta.setText(m.getRowCount()+" artículos | "+n+" pendientes");};
  m.addTableModelListener(e->{ok.setSelected(false);contar.run();});contar.run();solo.addActionListener(e->filtrar.run());buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){filtrar.run();}public void removeUpdate(DocumentEvent e){filtrar.run();}public void changedUpdate(DocumentEvent e){filtrar.run();}});
  Rectangle screen=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
  root.setPreferredSize(new Dimension(Math.min(1190,screen.width-100),Math.min(475,screen.height-150)));
  final List<Resultado> salida=new ArrayList<>();
  if(RecepcionUI.mostrar(owner,root,existentes?"Actualizar catálogo":"Clasificación de artículos","Confirmar datos",true,()->{
   if(!fin(t))return false;salida.clear();int pendientes=0, blancos=0;
   if(!ok.isSelected()){ayuda.setText("Marcá la verificación antes de confirmar.");return false;}
   for(int i=0;i<m.getRowCount();i++){
    var entrada=entradas.get(i);String n=text(m,i,1),a=canon(text(m,i,3),marcas),b=canon(text(m,i,4),cats),c=canon(text(m,i,5),rubros);
    if(n.isBlank()||n.length()>180||!IdentidadPdfService.mismaDescripcion(n,entrada.descripcion(),entrada.stock())||(existentes&&!IdentidadPdfService.mismaDescripcion(n,entrada.actual(),entrada.stock()))){seleccionar(t,solo,buscar,i);ayuda.setText("Nombre incompatible con la descripción: "+entrada.nombre());return false;}
    if(a.isBlank()||ClasificacionCatalogo.normal(a).equals("sin marca")){a=ClasificacionCatalogo.MARCA_PENDIENTE;blancos++;}
    if(b.isBlank()){b="Sin clasificar";blancos++;}
    if(c.isBlank()){c=rubro(b,cats,rubros);if(c.isBlank())c="Sin clasificar";blancos++;}
    String esperado=rubro(b,cats,rubros);final String categoriaFinal=b;boolean existente=cats.stream().anyMatch(x->ClasificacionCatalogo.normal(x.nombre()).equals(ClasificacionCatalogo.normal(categoriaFinal)));
    if(a.length()>100||b.length()>100||c.length()>100||(existente&&!ClasificacionCatalogo.normal(esperado).equals(ClasificacionCatalogo.normal(c)))||(!ClasificacionCatalogo.clasificacionPendiente(b)&&ClasificacionCatalogo.clasificacionPendiente(c))){seleccionar(t,solo,buscar,i);ayuda.setText("Revisá la categoría y el rubro: "+n);return false;}
    var d=new ClasificacionCatalogo.Datos(a,b,c);if(ClasificacionCatalogo.provisional(d))pendientes++;salida.add(new Resultado(n,d));
   }
   if(pendientes>0&&RecepcionUI.confirmar(owner,pendientes+" artículos tienen marca o clasificación pendiente. No se considerarán completos. ¿Continuar dejando esos datos para revisión?","Datos pendientes",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return false;
   return true;
  })!=0)return null;
  return List.copyOf(salida);
 }
 static boolean fin(JTable t){return !t.isEditing()||t.getCellEditor().stopCellEditing();}
 static String text(DefaultTableModel m,int r,int c){Object v=m.getValueAt(r,c);return v==null?"":v.toString().trim();}
 static String estado(DefaultTableModel m,int r){for(int c:new int[]{1,3,4,5})if(text(m,r,c).isBlank())return "Completar";return ClasificacionCatalogo.provisional(new ClasificacionCatalogo.Datos(text(m,r,3),text(m,r,4),text(m,r,5)))?"Pendiente":"Completo";}
 static void seleccionar(JTable t,JCheckBox solo,JTextField buscar,int r){solo.setSelected(false);buscar.setText("");int v=t.convertRowIndexToView(r);if(v>=0){t.changeSelection(v,1,false,false);t.scrollRectToVisible(t.getCellRect(v,1,true));}}
}
