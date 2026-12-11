package Dialogos;
import model.FacturaPdf;
import services.IdentificacionComercialService;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.*;
final class IdentidadComercialUI {
 static boolean revisar(Component parent, java.util.List<FacturaPdf.Linea> lineas){
 var filas=new ArrayList<FacturaPdf.Linea>();
 var m=new DefaultTableModel(new String[]{"Código PDF","Producto","Compra","Código actual","Identidad del código"},0){public boolean isCellEditable(int r,int c){return c==4;}};
 for(var l:lineas){if(!IdentificacionComercialService.gtin(l.codigo))continue;
 if(l.producto!=null && l.codigo.equals(l.producto.getCodigoBarra()))continue;
 filas.add(l);m.addRow(new Object[]{l.codigo,l.descripcion,l.unidad,l.producto==null?"Nuevo":l.producto.getCodigoBarra(),l.rolCodigo.isBlank()?"REFERENCIA":l.rolCodigo});}
 if(filas.isEmpty())return true;
 JTable t=new JTable(m);t.setRowHeight(28);t.getColumnModel().getColumn(1).setPreferredWidth(350);t.getColumnModel().getColumn(4).setPreferredWidth(150);
 t.getColumnModel().getColumn(4).setCellEditor(new DefaultCellEditor(new JComboBox<>(new String[]{"REFERENCIA","UNIDAD","PRESENTACION"})));
 JPanel p=new JPanel(new BorderLayout(5,5));p.add(new JLabel("Confirmá qué identifica cada GTIN. UNIDAD = envase individual; PRESENTACION = caja; REFERENCIA = sin verificar."),BorderLayout.NORTH);p.add(new JScrollPane(t));
 JButton lote=new JButton("Marcar seleccionados como EAN de unidad");t.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);lote.addActionListener(e->{if(t.isEditing())t.getCellEditor().stopCellEditing();for(int r:t.getSelectedRows())if(filas.get(r).codigo.length()!=14)m.setValueAt("UNIDAD",r,4);});p.add(lote,BorderLayout.SOUTH);p.setPreferredSize(new Dimension(1050,400));
 while(true){if(JOptionPane.showConfirmDialog(parent,p,"Identidad comercial V7.2",JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)!=JOptionPane.OK_OPTION)return false;if(t.isEditing()&&!t.getCellEditor().stopCellEditing())continue;boolean ok=true;for(int i=0;i<filas.size();i++)if("UNIDAD".equals(m.getValueAt(i,4))&&filas.get(i).codigo.length()==14){ok=false;break;}if(!ok){JOptionPane.showMessageDialog(parent,"GTIN-14 no se asigna como EAN de unidad en esta versión.");continue;}for(int i=0;i<filas.size();i++)filas.get(i).rolCodigo=m.getValueAt(i,4).toString();return true;}
 }
}
