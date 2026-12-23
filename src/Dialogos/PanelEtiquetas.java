package Dialogos;

import Configuracion.conexion;
import java.awt.*;
import java.sql.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.table.*;
import static util.CatalogoVisual.*;

/** Vista de etiquetas. Selecciona exactamente los códigos devueltos por la consulta anterior. */
final class PanelEtiquetas extends JPanel{
    private static final Pattern NUMERICO=Pattern.compile("[0-9]{8}|[0-9]{12,14}");
    static final class Fila{
        final String nombre,codigo,indice;final boolean numerico;
        boolean marcada;int copias=1;
        Fila(String n,String c){nombre=n;codigo=c;indice=(n+" "+c).toLowerCase(Locale.ROOT);numerico=NUMERICO.matcher(c==null?"":c).matches();}
    }
    static final class Modelo extends AbstractTableModel{
        final String[] cols={"Imprimir","Artículo","Código a imprimir","Copias"};
        List<Fila> filas=List.of();
        void reemplazar(List<Fila> datos){filas=List.copyOf(datos);fireTableDataChanged();}
        @Override public int getRowCount(){return filas.size();}
        @Override public int getColumnCount(){return cols.length;}
        @Override public String getColumnName(int c){return cols[c];}
        @Override public Class<?> getColumnClass(int c){return c==0?Boolean.class:c==3?Integer.class:String.class;}
        @Override public boolean isCellEditable(int r,int c){return c==0||c==3;}
        @Override public Object getValueAt(int r,int c){Fila f=filas.get(r);return switch(c){case 0->f.marcada;case 1->f.nombre;case 2->f.codigo;case 3->f.copias;default->null;};}
        @Override public void setValueAt(Object v,int r,int c){
            Fila f=filas.get(r);if(c==0)f.marcada=Boolean.TRUE.equals(v);else if(c==3&&v instanceof Integer n)f.copias=n;else return;
            fireTableCellUpdated(r,c);
        }
    }
    final Modelo m=new Modelo();
    final JTable t=new JTable(m){
        @Override public String getToolTipText(java.awt.event.MouseEvent e){
            int r=rowAtPoint(e.getPoint()),c=columnAtPoint(e.getPoint());return r<0||c<0?null:String.valueOf(getValueAt(r,c));
        }
    };
    private final TableRowSorter<Modelo> sorter=new TableRowSorter<>(m);
    private final JTextField buscar=new JTextField();
    private final JCheckBox propios=new JCheckBox("Ocultar códigos numéricos comerciales",true);
    private final JLabel estado=texto("Cargando catálogo…",12,Font.PLAIN,CYAN),
        visibles=texto("Consultando artículos…",13,Font.BOLD,INK),
        marcados=texto("Ningún artículo marcado",13,Font.BOLD,INK),
        ocultos=texto("Marcá los artículos y ajustá las copias.",12,Font.PLAIN,MUTED);
    private final JButton todos=boton("Marcar visibles",null,BLUE),ninguno=boton("Desmarcar todos",null,GRAY),
        imprimir=boton("Imprimir etiquetas A4","impresion",GREEN);
    private final javax.swing.Timer timer=new javax.swing.Timer(150,e->filtrar());
    private boolean listo;
    PanelEtiquetas(Callable<List<Fila>> proveedor,Runnable accionImprimir,Runnable cerrar){
        setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new EmptyBorder(12,14,12,14));
        JPanel top=new JPanel(new BorderLayout(0,9));top.setOpaque(false);
        top.add(encabezado("Impresión de etiquetas","Seleccioná artículos y cantidad de copias","impresion",estado),BorderLayout.NORTH);
        JPanel filtros=tarjeta(Color.WHITE,BORDER,14);filtros.setLayout(new BorderLayout(14,0));filtros.setBorder(new EmptyBorder(7,12,7,12));
        campo(buscar,"Buscar por artículo o código a imprimir");JPanel busqueda=new JPanel(new BorderLayout(10,0));busqueda.setOpaque(false);JLabel tituloBuscar=texto("Buscar artículo",12,Font.BOLD,INK);tituloBuscar.setLabelFor(buscar);busqueda.add(tituloBuscar,BorderLayout.WEST);busqueda.add(buscar,BorderLayout.CENTER);filtros.add(busqueda,BorderLayout.CENTER);
        propios.setOpaque(false);propios.setFont(fuente(Font.PLAIN,12));propios.setForeground(INK);
        JPanel filtro=new JPanel(new BorderLayout());filtro.setOpaque(false);filtro.add(propios,BorderLayout.CENTER);filtros.add(filtro,BorderLayout.EAST);
        top.add(filtros,BorderLayout.CENTER);add(top,BorderLayout.NORTH);
        tabla(t,30);t.setRowSorter(sorter);t.putClientProperty("terminateEditOnFocusLost",true);
        int[] widths={85,360,180,80};int[] min={75,190,140,70};
        for(int i=0;i<4;i++){TableColumn c=t.getColumnModel().getColumn(i);c.setPreferredWidth(widths[i]);c.setMinWidth(min[i]);}
        t.getColumnModel().getColumn(0).setMaxWidth(100);t.getColumnModel().getColumn(3).setMaxWidth(100);
        DefaultTableCellRenderer r=new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable a,Object o,boolean s,boolean f,int row,int col){
                super.getTableCellRendererComponent(a,o,s,f,row,col);colorFila(this,a,s,row);int c=a.convertColumnIndexToModel(col);
                setHorizontalAlignment(c==3?RIGHT:LEFT);if(c==2){setFont(fuente(Font.BOLD,13));if(!s)setForeground(BLUE);}return this;
            }
        };
        t.setDefaultRenderer(String.class,r);t.setDefaultRenderer(Integer.class,r);
        t.setDefaultRenderer(Boolean.class,new CheckboxRenderer());
        JPanel card=tarjeta(Color.WHITE,BORDER,14);card.setLayout(new BorderLayout(0,5));card.setBorder(new EmptyBorder(8,9,9,9));card.add(visibles,BorderLayout.NORTH);card.add(scroll(t),BorderLayout.CENTER);add(card,BorderLayout.CENTER);
        JPanel pie=tarjeta(Color.WHITE,BORDER,14);pie.setLayout(new BorderLayout(0,7));pie.setBorder(new EmptyBorder(7,12,7,12));
        JPanel notas=new JPanel(new GridLayout(2,1,0,2));notas.setOpaque(false);notas.add(marcados);notas.add(ocultos);pie.add(notas,BorderLayout.NORTH);
        JPanel acciones=new JPanel(new BorderLayout());acciones.setOpaque(false);
        JPanel izq=new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));izq.setOpaque(false);izq.add(todos);izq.add(ninguno);acciones.add(izq,BorderLayout.WEST);
        JPanel der=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,0));der.setOpaque(false);
        JButton close=boton("Cerrar",null,GRAY);der.add(close);der.add(imprimir);acciones.add(der,BorderLayout.EAST);pie.add(acciones,BorderLayout.SOUTH);add(pie,BorderLayout.SOUTH);
        timer.setRepeats(false);
        buscar.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){timer.restart();}public void removeUpdate(DocumentEvent e){timer.restart();}public void changedUpdate(DocumentEvent e){timer.restart();}});
        buscar.addActionListener(e->filtrar());propios.addActionListener(e->filtrar());
        todos.addActionListener(e->marcarVisibles());ninguno.addActionListener(e->desmarcar());
        close.addActionListener(e->cerrar.run());imprimir.addActionListener(e->{if(terminarEdicion()){filtrar();accionImprimir.run();}});
        m.addTableModelListener(e->{if(listo)contar();});
        t.setEnabled(false);habilitar();
        new SwingWorker<List<Fila>,Void>(){
            @Override protected List<Fila> doInBackground()throws Exception{return proveedor.call();}
            @Override protected void done(){
                try{m.reemplazar(get());listo=true;t.setEnabled(true);estado.setText("Catálogo disponible");filtrar();}
                catch(Exception e){estado.setText("No se pudo cargar");estado.setForeground(new Color(255,199,147));visibles.setText("No se pudieron consultar los artículos");System.err.println("Etiquetas: "+e.getMessage());}
                finally{habilitar();}
            }
        }.execute();
    }
    static List<Fila> consultar()throws SQLException{
        List<Fila> filas=new ArrayList<>();
        // SQL original: no redefine el código a imprimir, ni su tipo ni sus candidatos.
        try(Connection c=conexion.getConexion();Statement q=c.createStatement();ResultSet r=q.executeQuery("SELECT nombre,COALESCE(NULLIF(TRIM(codigo_barra),''),codigo) FROM producto WHERE activo=1 AND COALESCE(NULLIF(TRIM(codigo_barra),''),codigo) NOT LIKE 'PDF-%' ORDER BY nombre")){
            while(r.next())filas.add(new Fila(r.getString(1),r.getString(2)));
        }
        return filas;
    }
    private boolean terminarEdicion(){return !t.isEditing()||t.getCellEditor().stopCellEditing();}
    private void marcarVisibles(){
        if(!listo||!terminarEdicion())return;filtrar();
        for(int i=0;i<t.getRowCount();i++)m.filas.get(t.convertRowIndexToModel(i)).marcada=true;
        m.fireTableDataChanged();contar();
    }
    private void desmarcar(){
        if(!listo||!terminarEdicion())return;
        for(Fila f:m.filas)f.marcada=false;m.fireTableDataChanged();contar();
    }
    private void filtrar(){
        timer.stop();if(!listo||!terminarEdicion())return;
        String q=buscar.getText().toLowerCase(Locale.ROOT);boolean ocultar=propios.isSelected();
        sorter.setRowFilter(new RowFilter<>(){
            @Override public boolean include(Entry<? extends Modelo,? extends Integer> e){Fila f=m.filas.get(e.getIdentifier());return (!ocultar||!f.numerico)&&f.indice.contains(q);}
        });contar();
    }
    private void contar(){
        if(!listo)return;
        long copias=0;int articulos=0,hidden=0;boolean invalida=false;
        for(int i=0;i<m.getRowCount();i++){
            Fila f=m.filas.get(i);if(f.marcada){articulos++;copias+=f.copias;invalida|=f.copias<1||f.copias>1000;if(t.convertRowIndexToView(i)<0)hidden++;}
        }
        visibles.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d visibles  /  %,d artículos",t.getRowCount(),m.getRowCount()));
        marcados.setText(String.format(Locale.forLanguageTag("es-AR"),"%,d artículos marcados  ·  %,d copias",articulos,copias));
        ocultos.setForeground(hidden>0||invalida||copias>10000?RED:MUTED);
        if(invalida||copias>10000)ocultos.setText("Revisá copias: 1–1000 por artículo, máx. 10000."+(hidden>0?" Incluye "+hidden+" marcados ocultos.":""));
        else if(hidden>0)ocultos.setText(hidden+" marcados están ocultos por el filtro y también se imprimirán.");
        else ocultos.setText("Se imprimen códigos existentes, sin modificar el catálogo.");
        habilitar();
    }
    private void habilitar(){todos.setEnabled(listo&&t.getRowCount()>0);ninguno.setEnabled(listo);imprimir.setEnabled(listo);}
    private static class CheckboxRenderer extends JCheckBox implements TableCellRenderer{
        CheckboxRenderer(){setHorizontalAlignment(CENTER);setOpaque(true);}
        @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean sel,boolean focus,int row,int col){
            setSelected(Boolean.TRUE.equals(v));setBackground(sel?t.getSelectionBackground():row%2==0?Color.WHITE:STRIPE);setForeground(INK);return this;
        }
    }
}
