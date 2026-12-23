package Paneles;
import java.awt.*;
import java.math.BigDecimal;
import javax.swing.*;
import model.Cliente;
import static util.CatalogoVisual.*;
import static util.CajaVisual.*;
import static Paneles.PanelClientes.safe;

/** Formulario compartido para alta, modificación y detalle. No accede a SQL. */
final class ClienteFicha extends JPanel{
    final Cliente original;final boolean readOnly;
    final JTextField nombre=new JTextField(),apellido=new JTextField(),razon=new JTextField(),documento=new JTextField(),telefono=new JTextField(),email=new JTextField(),direccion=new JTextField(),localidad=new JTextField(),limite=new JTextField("0");
    final JComboBox<String> provincia=new JComboBox<>(new String[]{"","Chaco","Corrientes","Buenos Aires","CABA","Catamarca","Chubut","Córdoba","Entre Ríos","Formosa","Jujuy","La Pampa","La Rioja","Mendoza","Misiones","Neuquén","Río Negro","Salta","San Juan","San Luis","Santa Cruz","Santa Fe","Santiago del Estero","Tierra del Fuego","Tucumán"});
    final JComboBox<String> tipoDoc=new JComboBox<>(new String[]{"","DNI","CUIT","CUIL","PASAPORTE","OTRO"});
    final JComboBox<String> iva=new JComboBox<>(new String[]{"","CONSUMIDOR FINAL","RESPONSABLE INSCRIPTO","MONOTRIBUTISTA","EXENTO","NO RESPONSABLE"});
    final JComboBox<String> tipo=new JComboBox<>(new String[]{"MINORISTA","MAYORISTA"});
    final JCheckBox corriente=new JCheckBox("Permite cuenta corriente"),activo=new JCheckBox("Cliente activo",true);
    final JTabbedPane tabs=new JTabbedPane();
    final JButton guardar=boton("Guardar cliente","guardar",GREEN);
    final JLabel aviso=texto("Nombre y apellido o razón social son obligatorios.",12,Font.PLAIN,MUTED);
    private final JLabel cuentaEstado=texto("Cuenta corriente deshabilitada",14,Font.BOLD,MUTED);
    @FunctionalInterface interface Guardar {void guardar(Cliente c)throws Exception;}
    ClienteFicha(Cliente c,boolean read,Runnable cerrar,Guardar guardado){
        original=c;readOnly=read;
        setLayout(new BorderLayout(0,9));setBackground(BG);setBorder(new javax.swing.border.EmptyBorder(12,14,12,14));
        add(encabezado(c==null?"Nuevo cliente":read?"Ficha del cliente":"Modificar cliente",c==null?"Alta de cliente · Datos comerciales":c.getNombreMostrar()+" · ID "+c.getIdCliente(),"usuarios",null),BorderLayout.NORTH);
        tabs.setFont(fuente(Font.BOLD,13));tabs.setForeground(INK);tabs.addTab("Datos personales y comerciales",general());tabs.addTab("Cuenta corriente y estado",cuenta());add(tabs,BorderLayout.CENTER);
        JButton cancelar=boton(read?"Cerrar":"Cancelar",null,GRAY);cancelar.addActionListener(e->cerrar.run());
        guardar.setText(c==null?"Registrar cliente":"Guardar cambios");guardar.setPreferredSize(new Dimension(180,37));guardar.setVisible(!read);
        if(read)aviso.setText("Modo consulta · Los datos no son editables.");
        add(footer(aviso,cancelar,guardar),BorderLayout.SOUTH);
        corriente.addActionListener(e->{syncCredito();actualizarCuenta();});tipoDoc.addActionListener(e->actualizarTipoDocumento());
        activo.addActionListener(e->actualizarCuenta());
        if(c!=null)llenar(c);else{iva.setSelectedItem("CONSUMIDOR FINAL");provincia.setSelectedItem("Chaco");syncCredito();}
        actualizarTipoDocumento();actualizarCuenta();if(read)bloquear(this);
        guardar.addActionListener(e->{if(read)return;try{Cliente datos=datos();guardar.setEnabled(false);guardado.guardar(datos);}catch(Exception ex){aviso.setText(ex.getMessage()==null?"No se pudo guardar la ficha.":ex.getMessage());aviso.setForeground(RED);aviso.setToolTipText(aviso.getText());}finally{guardar.setEnabled(true);}});
        if(c==null)SwingUtilities.invokeLater(()->nombre.requestFocusInWindow());
    }
    private JPanel general(){
        JPanel columns=new JPanel(new GridLayout(1,2,12,0));columns.setOpaque(false);
        JPanel identidad=seccion("Identificación","usuarios",PALE_BLUE);
        identidad.add(field("Razón social / Empresa",razon));identidad.add(rowFields(field("Nombre",nombre),field("Apellido",apellido)));
        identidad.add(rowFields(field("Tipo de documento",tipoDoc),field("Nro. documento",documento)));
        identidad.add(field("Condición IVA",iva));identidad.add(field("Tipo de cliente",tipo));
        JPanel contacto=seccion("Contacto y ubicación","empresa",Color.WHITE);
        contacto.add(field("Teléfono",telefono));contacto.add(field("Email",email));contacto.add(field("Dirección",direccion));contacto.add(rowFields(field("Localidad",localidad),field("Provincia",provincia)));
        contacto.add(Box.createVerticalGlue());columns.add(identidad);columns.add(contacto);return wrap(columns);
    }
    private JPanel cuenta(){
        JPanel columns=new JPanel(new GridLayout(1,2,12,0));columns.setOpaque(false);
        JPanel estado=seccion("Estado del cliente","seguridad",Color.WHITE);
        activo.setOpaque(false);activo.setFont(fuente(Font.BOLD,15));activo.setForeground(GREEN);estado.add(rowFields(activo));estado.add(Box.createVerticalStrut(8));estado.add(texto("El estado controla la disponibilidad del cliente.",12,Font.PLAIN,MUTED));estado.add(Box.createVerticalGlue());
        JPanel credito=seccion("Cuenta corriente","pagos",PALE_BLUE);
        corriente.setOpaque(false);corriente.setFont(fuente(Font.BOLD,14));corriente.setForeground(INK);credito.add(rowFields(corriente));
        JPanel importe=monto("Límite de crédito ($)",limite,BLUE);importe.setAlignmentX(Component.LEFT_ALIGNMENT);importe.setMaximumSize(new Dimension(Integer.MAX_VALUE,130));credito.add(importe);credito.add(Box.createVerticalStrut(8));cuentaEstado.setAlignmentX(Component.LEFT_ALIGNMENT);credito.add(cuentaEstado);
        JLabel nota=texto("<html>Esta ficha configura la habilitación y el límite de crédito.<br>No muestra saldo ni registra cobros.</html>",12,Font.PLAIN,MUTED);nota.setAlignmentX(Component.LEFT_ALIGNMENT);credito.add(Box.createVerticalStrut(10));credito.add(nota);credito.add(Box.createVerticalGlue());
        columns.add(estado);columns.add(credito);return wrap(columns);
    }
    private void actualizarCuenta(){activo.setForeground(activo.isSelected()?GREEN:RED);cuentaEstado.setText(corriente.isSelected()?"Cuenta corriente habilitada":"Cuenta corriente deshabilitada");cuentaEstado.setForeground(corriente.isSelected()?GREEN:MUTED);}
    private JPanel seccion(String name,String icon,Color bg){
        JPanel p=card(bg,14);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));JLabel titulo=texto(name,16,Font.BOLD,INK);titulo.setIcon(util.ConfiguracionVisual.icono(icon,21,BLUE));titulo.setIconTextGap(8);titulo.setAlignmentX(Component.LEFT_ALIGNMENT);p.add(titulo);p.add(Box.createVerticalStrut(12));return p;
    }
    private JPanel wrap(JPanel p){
        JPanel root=new JPanel(new BorderLayout());root.setBackground(BG);root.setBorder(new javax.swing.border.EmptyBorder(9,3,3,3));root.add(p,BorderLayout.NORTH);
        JScrollPane s=new JScrollPane(root,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        s.setBorder(null);s.getVerticalScrollBar().setUnitIncrement(16);JPanel out=new JPanel(new BorderLayout());out.add(s);return out;
    }
    private JPanel rowFields(JComponent... fields){JPanel p=new JPanel(new GridLayout(1,fields.length,10,0));p.setOpaque(false);p.setAlignmentX(Component.LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,75));for(JComponent c:fields)p.add(c);return p;}
    private JPanel field(String label,JComponent input){
        if(readOnly&&input instanceof JComboBox<?> cb){JTextField valor=new JTextField(String.valueOf(cb.getSelectedItem()));valor.setEditable(false);cb.addItemListener(e->valor.setText(safe((String)cb.getSelectedItem())));cb.setEnabled(false);input=valor;}
        if(input instanceof JTextField f)campo(f,label);else if(input instanceof JComboBox<?> cb)combo(cb,150);input.setPreferredSize(new Dimension(150,33));
        JPanel p=campoConTitulo(label,input);p.setAlignmentX(Component.LEFT_ALIGNMENT);p.setMaximumSize(new Dimension(Integer.MAX_VALUE,67));p.setBorder(new javax.swing.border.EmptyBorder(0,0,4,0));return p;
    }
        private void actualizarTipoDocumento(){
            String d=(String)tipoDoc.getSelectedItem();
            documento.setToolTipText("CUIT".equals(d)||"CUIL".equals(d)?"Ingresá el número con 11 dígitos (con o sin guiones)":"Número de documento del cliente");
        }
        void validarFormulario(){
            boolean empresa=!val(razon).isBlank();
            if(!empresa && (val(nombre).isBlank()||val(apellido).isBlank())){
                tabs.setSelectedIndex(0);nombre.requestFocusInWindow();
                throw new IllegalArgumentException("Ingresá nombre y apellido, o completá la razón social de la empresa.");
            }
            String td=(String)tipoDoc.getSelectedItem(),nd=val(documento);
            if((td==null||td.isBlank())!=nd.isBlank()){
                tabs.setSelectedIndex(0);tipoDoc.requestFocusInWindow();
                throw new IllegalArgumentException("Completá tanto el tipo como el número de documento, o dejá ambos vacíos.");
            }
            if(!nd.isBlank() && !nd.matches("[A-Za-z0-9./ -]{4,30}")){
                tabs.setSelectedIndex(0);documento.requestFocusInWindow();
                throw new IllegalArgumentException("El número de documento tiene un formato inválido.");
            }
            if(("CUIT".equals(td)||"CUIL".equals(td))&&!nd.isBlank()&&nd.replaceAll("[^0-9]","").length()!=11){
                tabs.setSelectedIndex(0);documento.requestFocusInWindow();
                throw new IllegalArgumentException("El CUIT/CUIL debe contener 11 dígitos.");
            }
            if(!val(email).isBlank()&&!val(email).matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")){
                tabs.setSelectedIndex(0);email.requestFocusInWindow();
                throw new IllegalArgumentException("Revisá el formato del correo electrónico.");
            }
            if(corriente.isSelected()){
                BigDecimal valor;
                try{valor=credito();}catch(NumberFormatException ex){
                    tabs.setSelectedIndex(1);limite.requestFocusInWindow();
                    throw new IllegalArgumentException("El límite de crédito debe ser un importe válido.");
                }
                if(valor.signum()<0){
                    tabs.setSelectedIndex(1);limite.requestFocusInWindow();
                    throw new IllegalArgumentException("El límite de crédito no puede ser negativo.");
                }
            }
        }
        private void syncCredito(){limite.setEnabled(corriente.isSelected()&&!readOnly);if(!corriente.isSelected()&&!readOnly)limite.setText("0");}
        private void llenar(Cliente c){nombre.setText(safe(c.getNombre()));apellido.setText(safe(c.getApellido()));razon.setText(safe(c.getRazonSocial()));documento.setText(safe(c.getNroDocumento()));telefono.setText(safe(c.getTelefono()));email.setText(safe(c.getEmail()));direccion.setText(safe(c.getDireccion()));localidad.setText(safe(c.getLocalidad()));select(tipoDoc,c.getTipoDocumento());select(iva,c.getCondicionIva());select(tipo,c.getTipoCliente());select(provincia,c.getProvincia());corriente.setSelected(c.isPermiteCuentaCorriente());limite.setText(c.getLimiteCredito()==null?"0":formatoCredito(c.getLimiteCredito()));activo.setSelected(c.isActivo());syncCredito();}
        private void select(JComboBox<String> cb,String v){if(v==null||v.isBlank())return;boolean found=false;for(int i=0;i<cb.getItemCount();i++)if(v.equalsIgnoreCase(cb.getItemAt(i))){cb.setSelectedIndex(i);found=true;break;}if(!found){cb.addItem(v);cb.setSelectedItem(v);}}
        private void bloquear(Container c){for(Component component:c.getComponents()){if(component instanceof JTextField f)f.setEditable(false);if(component instanceof JComboBox<?> cb)cb.setEnabled(false);if(component instanceof JCheckBox ck)ck.setEnabled(false);if(component instanceof Container cont)bloquear(cont);}}
        private static String formatoCredito(BigDecimal n){java.text.NumberFormat f=java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag("es-AR"));f.setMinimumFractionDigits(2);f.setMaximumFractionDigits(Math.max(2,n.scale()));return f.format(n);}
        private static String val(JTextField t){return t.getText().trim();}
        private BigDecimal credito(){String s=val(limite).replace("$","").replace(" ","");if(s.isEmpty())return BigDecimal.ZERO;if(s.contains(","))s=s.replace(".","").replace(",",".");return new BigDecimal(s);}

    Cliente datos(){
        validarFormulario();Cliente c=new Cliente();if(original!=null)c.setIdCliente(original.getIdCliente());c.setNombre(val(nombre));c.setApellido(val(apellido));c.setRazonSocial(val(razon));c.setTipoDocumento((String)tipoDoc.getSelectedItem());c.setNroDocumento(val(documento));c.setCondicionIva((String)iva.getSelectedItem());c.setTipoCliente((String)tipo.getSelectedItem());c.setTelefono(val(telefono));c.setEmail(val(email));c.setDireccion(val(direccion));c.setLocalidad(val(localidad));c.setProvincia((String)provincia.getSelectedItem());c.setActivo(activo.isSelected());c.setPermiteCuentaCorriente(corriente.isSelected());c.setLimiteCredito(corriente.isSelected()?credito():BigDecimal.ZERO);return c;
    }
}
