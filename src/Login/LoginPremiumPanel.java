package Login;

import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Arrays;
import java.util.function.BiConsumer;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import util.ConfiguracionVisual;

/** Presentación local al login: no cambia el tema global ni las reglas de seguridad. */
public final class LoginPremiumPanel extends JPanel {
    private static final Color NAVY = ConfiguracionVisual.NAVY, INK = ConfiguracionVisual.INK;
    private static final Color BLUE = ConfiguracionVisual.BLUE, CYAN = ConfiguracionVisual.CYAN;
    private static final Color BG = ConfiguracionVisual.BG, MUTED = ConfiguracionVisual.MUTED;
    private static final Color FIELD = new Color(246,249,252), BORDER = new Color(194,210,223);
    private static final Color GREEN = ConfiguracionVisual.GREEN, RED = new Color(169,45,54);
    private final JTextField usuario = new JTextField();
    private final JPasswordField clave = new JPasswordField();
    private final JLabel mensaje = new JLabel(" ");
    private final JButton entrar = new BotonPrincipal("Iniciar sesión");
    private final JButton ojo = new BotonIcono("eye", "Mostrar contraseña");
    private final char echo;
    private final BiConsumer<String,String> acceso;
    private boolean ocupada;

    public LoginPremiumPanel(BiConsumer<String,String> acceso, Runnable ayuda) {
        this.acceso = acceso;
        setLayout(new GridBagLayout());
        setBackground(NAVY);
        setPreferredSize(new Dimension(1080, 620));
        configurarCampo(usuario, "Usuario");
        configurarCampo(clave, "Contraseña");
        echo = clave.getEchoChar() == 0 ? '\u2022' : clave.getEchoChar();
        clave.setEchoChar(echo);
        JPanel marca = crearMarca();
        JPanel login = crearFormulario(ayuda);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy=0; c.fill=GridBagConstraints.BOTH; c.weighty=1;
        c.gridx=0; c.weightx=.44; add(marca,c);
        c.gridx=1; c.weightx=.56; add(login,c);
        usuario.addActionListener(e -> clave.requestFocusInWindow());
        clave.addActionListener(e -> enviar());
        entrar.addActionListener(e -> enviar());
        ojo.addActionListener(e -> {
            boolean mostrar = clave.getEchoChar() != 0;
            clave.setEchoChar(mostrar ? (char)0 : echo);
            ojo.setIcon(icono(mostrar ? "eye-off":"eye", 20, MUTED));
            String texto = mostrar ? "Ocultar contraseña":"Mostrar contraseña";
            ojo.setToolTipText(texto); ojo.getAccessibleContext().setAccessibleName(texto);
            clave.requestFocusInWindow();
        });
        DocumentListener limpiar = new DocumentListener(){
            public void insertUpdate(DocumentEvent e){limpiarMensaje();}
            public void removeUpdate(DocumentEvent e){limpiarMensaje();}
            public void changedUpdate(DocumentEvent e){limpiarMensaje();}
        };
        usuario.getDocument().addDocumentListener(limpiar);
        clave.getDocument().addDocumentListener(limpiar);
    }

    public void enfocarUsuario(){ usuario.requestFocusInWindow(); }
    private void limpiarMensaje(){ if(!ocupada) mensaje.setText(" "); }
    public void mostrarError(String texto){
        clave.setText("");
        clave.setEchoChar(echo);
        ojo.setIcon(icono("eye",20,MUTED));
        ojo.setToolTipText("Mostrar contraseña");
        ojo.getAccessibleContext().setAccessibleName("Mostrar contraseña");
        // HTML escapado para envolver errores largos sin truncarlos.
        mensaje.setText("<html>"+texto.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")+"</html>");
        clave.requestFocusInWindow();
    }
    private void enviar(){
        if(ocupada) return;
        String u=usuario.getText().trim();
        char[] secret=clave.getPassword();
        if(u.isBlank()){mensaje.setText("Ingresá tu usuario.");usuario.requestFocusInWindow();Arrays.fill(secret,'\0');return;}
        String p=new String(secret); Arrays.fill(secret,'\0');
        if(p.isBlank()){mensaje.setText("Ingresá tu contraseña.");clave.requestFocusInWindow();return;}
        ocupada=true; entrar.setEnabled(false);
        try { acceso.accept(u,p); }
        finally { ocupada=false; entrar.setEnabled(true); }
    }

    private JPanel crearMarca(){
        JPanel p=new MarcaPanel();
        p.setLayout(new GridBagLayout());
        p.setBorder(new EmptyBorder(32,34,26,34));
        p.setPreferredSize(new Dimension(450,620));
        p.setMinimumSize(new Dimension(370,500));
        GridBagConstraints c=new GridBagConstraints();
        c.gridx=0;c.gridy=0;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.anchor=GridBagConstraints.WEST;
        JLabel logo=new JLabel();
        BufferedImage img=leer("/img/serena_soft_marca.png");
        if(img!=null){
            int w=315,h=(int)Math.round(w*img.getHeight()/(double)img.getWidth());
            ImageIcon marca = new ImageIcon(img.getScaledInstance(w,h,Image.SCALE_SMOOTH));
            logo.setIcon(marca);
        }else{logo.setText("SERENA SOFT");logo.setFont(font(Font.BOLD,28));logo.setForeground(Color.WHITE);}
        logo.getAccessibleContext().setAccessibleName("Serena Soft - Desarrollo de Software");
        p.add(logo,c);
        c.gridy++; c.insets=new Insets(17,0,0,0);
        JPanel titulo=new JPanel(new GridLayout(2,1,0,1));titulo.setOpaque(false);
        titulo.add(etiqueta("Tu negocio.",30,Font.BOLD,Color.WHITE));
        titulo.add(etiqueta("Todo bajo control.",30,Font.BOLD,Color.WHITE));
        p.add(titulo,c);
        c.gridy++;c.insets=new Insets(10,0,0,0);
        p.add(etiqueta("Sistema de gestión comercial",15,Font.PLAIN,new Color(200,222,239)),c);
        c.gridy++; c.weighty=1;c.fill=GridBagConstraints.BOTH;c.insets=new Insets(0,0,0,0);
        p.add(Box.createGlue(),c);
        c.gridy++;c.weighty=0;c.fill=GridBagConstraints.HORIZONTAL;
        JPanel modulos=new JPanel(new GridLayout(1,3,8,0));modulos.setOpaque(false);
        modulos.add(modulo("comprobantes","Ventas"));
        modulos.add(modulo("productos","Stock"));
        modulos.add(modulo("pagos","Caja"));
        p.add(modulos,c);
        return p;
    }
    private JPanel modulo(String tipo,String texto){
        JPanel panel=new Redondeado(new Color(18,40,66,225),new Color(86,145,180,130),13);
        panel.setLayout(new FlowLayout(FlowLayout.CENTER,7,12));
        JLabel l=etiqueta(texto,12,Font.BOLD,new Color(230,243,250));
        l.setIcon(ConfiguracionVisual.icono(tipo,18,CYAN));l.setIconTextGap(7);
        panel.add(l);return panel;
    }
    private JPanel crearFormulario(Runnable ayuda){
        JPanel fondo=new JPanel(new GridBagLayout());fondo.setBackground(BG);
        fondo.setPreferredSize(new Dimension(570,620));
        fondo.setMinimumSize(new Dimension(470,500));
        JPanel card=new Redondeado(Color.WHITE,BORDER,24);
        card.setLayout(new GridBagLayout());
        card.setBorder(new EmptyBorder(23,34,20,34));
        card.setPreferredSize(new Dimension(438,502));
        card.setMinimumSize(new Dimension(398,496));
        GridBagConstraints c=new GridBagConstraints();
        c.gridx=0;c.gridy=0;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.anchor=GridBagConstraints.WEST;
        JLabel sello=new JLabel(ConfiguracionVisual.icono("seguridad",25,GREEN),SwingConstants.CENTER);
        JPanel cajaSello=new Redondeado(new Color(225,242,239),null,15);
        cajaSello.setLayout(new GridBagLayout());cajaSello.add(sello);
        cajaSello.setPreferredSize(new Dimension(44,44));cajaSello.setMinimumSize(new Dimension(44,44));
        c.fill=GridBagConstraints.NONE;card.add(cajaSello,c);
        c.gridy++;c.fill=GridBagConstraints.HORIZONTAL;c.insets=new Insets(10,0,0,0);
        card.add(etiqueta("Iniciar sesión",32,Font.BOLD,INK),c);
        c.gridy++;c.insets=new Insets(4,0,0,0);
        card.add(etiqueta("Ingresá tus credenciales para continuar.",14,Font.PLAIN,MUTED),c);
        c.gridy++; c.insets=new Insets(17,0,6,0);
        JLabel lUsuario=etiqueta("Usuario",13,Font.BOLD,INK);lUsuario.setLabelFor(usuario);card.add(lUsuario,c);
        c.gridy++;c.insets=new Insets(0,0,0,0);card.add(campo(usuario,"user",null),c);
        c.gridy++;c.insets=new Insets(13,0,6,0);
        JLabel lClave=etiqueta("Contraseña",13,Font.BOLD,INK);lClave.setLabelFor(clave);card.add(lClave,c);
        c.gridy++;c.insets=new Insets(0,0,0,0);card.add(campo(clave,"lock",ojo),c);
        c.gridy++;c.insets=new Insets(5,0,4,0);
        mensaje.setFont(font(Font.PLAIN,12));mensaje.setForeground(RED);
        mensaje.setPreferredSize(new Dimension(340,32));mensaje.setMinimumSize(new Dimension(100,32));
        card.add(mensaje,c);
        c.gridy++;c.insets=new Insets(0,0,0,0);card.add(entrar,c);
        JButton link=new JButton("¿Olvidaste tu contraseña?");
        link.setUI(new BasicButtonUI());
        link.setFont(font(Font.BOLD,12));link.setForeground(BLUE);
        link.setContentAreaFilled(false);link.setBorder(new EmptyBorder(6,8,6,8));
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));link.addActionListener(e->ayuda.run());
        c.gridy++;c.insets=new Insets(9,0,0,0);c.fill=GridBagConstraints.NONE;c.anchor=GridBagConstraints.CENTER;
        card.add(link,c);
        GridBagConstraints pos=new GridBagConstraints();pos.gridx=0;pos.gridy=0;pos.weightx=1;pos.weighty=1;pos.anchor=GridBagConstraints.CENTER;
        pos.insets=new Insets(14,18,14,18);fondo.add(card,pos);
        return fondo;
    }
    private JPanel campo(JTextField t,String tipo,JButton extra){
        Redondeado panel=new Redondeado(FIELD,BORDER,12);
        panel.setLayout(new BorderLayout(8,0));panel.setBorder(new EmptyBorder(2,13,2,7));
        panel.setPreferredSize(new Dimension(350,50));panel.setMinimumSize(new Dimension(200,48));
        JLabel ico=new JLabel(icono(tipo,20,MUTED));panel.add(ico,BorderLayout.WEST);
        panel.add(t,BorderLayout.CENTER);if(extra!=null)panel.add(extra,BorderLayout.EAST);
        t.addFocusListener(new FocusAdapter(){
            public void focusGained(FocusEvent e){panel.linea=BLUE;panel.grosor=2;panel.repaint();}
            public void focusLost(FocusEvent e){panel.linea=BORDER;panel.grosor=1;panel.repaint();}
        });
        return panel;
    }
    private static void configurarCampo(JTextField t,String nombre){
        t.setFont(font(Font.PLAIN,15));t.setForeground(INK);t.setCaretColor(BLUE);
        t.setOpaque(false);t.setBorder(new EmptyBorder(0,0,0,4));
        t.getAccessibleContext().setAccessibleName(nombre);t.setName(nombre);
    }
    private static Font font(int estilo,int size){return ConfiguracionVisual.font(estilo,size);}
    private static JLabel etiqueta(String text,int size,int estilo,Color color){
        JLabel l=new JLabel(text);l.setFont(font(estilo,size));l.setForeground(color);return l;
    }
    private static BufferedImage leer(String ruta){
        try(var in=LoginPremiumPanel.class.getResourceAsStream(ruta)){return in==null?null:ImageIO.read(in);}
        catch(IOException e){return null;}
    }
    private static Graphics2D suave(Graphics g){
        Graphics2D p=(Graphics2D)g.create();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        p.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);return p;
    }
    private static class Redondeado extends JPanel{
        final Color fondo;Color linea;final int radio;int grosor=1;
        Redondeado(Color fondo,Color linea,int radio){this.fondo=fondo;this.linea=linea;this.radio=radio;setOpaque(false);}
        protected void paintComponent(Graphics g){
            super.paintComponent(g);Graphics2D p=suave(g);
            p.setColor(fondo);p.fillRoundRect(0,0,getWidth(),getHeight(),radio,radio);
            if(linea!=null){p.setColor(linea);p.setStroke(new BasicStroke(grosor));p.drawRoundRect(1,1,getWidth()-3,getHeight()-3,radio,radio);}
            p.dispose();
        }
    }
    private static class MarcaPanel extends JPanel{
        private final BufferedImage foto=leer("/img/login_serena.png");
        MarcaPanel(){setBackground(NAVY);}
        protected void paintComponent(Graphics g){
            super.paintComponent(g);Graphics2D p=suave(g);int w=getWidth(),h=getHeight();if(w<1||h<1){p.dispose();return;}
            if(foto!=null){
                int area=(int)(h*.72), y=h-area;
                double s=Math.max(w/(double)foto.getWidth(),area/(double)foto.getHeight());
                int fw=(int)Math.ceil(foto.getWidth()*s),fh=(int)Math.ceil(foto.getHeight()*s);
                Shape clip=p.getClip();p.clipRect(0,y,w,area);p.drawImage(foto,(w-fw)/2,y+(area-fh)/2,fw,fh,null);p.setClip(clip);
                p.setPaint(new LinearGradientPaint(0,0,0,h,new float[]{0,.26f,.53f,.80f,1},
                    new Color[]{NAVY,NAVY,new Color(18,40,66,175),new Color(18,40,66,30),new Color(18,40,66,235)}));
                p.fillRect(0,0,w,h);
            }
            p.setColor(CYAN);p.fillRect(0,0,4,h);
            p.dispose();
        }
    }
    private static class BotonPrincipal extends JButton{
        BotonPrincipal(String texto){
            super(texto);setUI(new BasicButtonUI());setOpaque(false);setContentAreaFilled(false);setBorderPainted(false);
            setRolloverEnabled(true);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));setForeground(Color.WHITE);
            setFont(font(Font.BOLD,15));setPreferredSize(new Dimension(350,49));setMinimumSize(new Dimension(200,48));setIcon(icono("arrow",20,Color.WHITE));
            setHorizontalTextPosition(SwingConstants.LEFT);setIconTextGap(10);
        }
        protected void paintComponent(Graphics g){
            Graphics2D p=suave(g);
            p.setColor(!isEnabled()?MUTED:getModel().isPressed()?GREEN.darker():getModel().isRollover()?new Color(14,138,111):GREEN);
            p.fillRoundRect(0,0,getWidth(),getHeight(),13,13);
            if(hasFocus()){p.setColor(CYAN);p.setStroke(new BasicStroke(2));p.drawRoundRect(3,3,getWidth()-7,getHeight()-7,9,9);}p.dispose();
            super.paintComponent(g);
        }
    }
    private static class BotonIcono extends JButton{
        BotonIcono(String tipo,String descripcion){
            super(icono(tipo,20,MUTED));setUI(new BasicButtonUI());setContentAreaFilled(false);setBorder(new EmptyBorder(4,4,4,4));setPreferredSize(new Dimension(36,42));
            setToolTipText(descripcion);getAccessibleContext().setAccessibleName(descripcion);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
    }
    private static Icon icono(String tipo,int size,Color color){
        return new Icon(){
            public int getIconWidth(){return size;}public int getIconHeight(){return size;}
            public void paintIcon(Component c,Graphics g,int x,int y){
                Graphics2D p=suave(g);p.translate(x,y);p.scale(size/24.,size/24.);p.setColor(color);
                p.setStroke(new BasicStroke(1.7f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                switch(tipo){
                    case "user" -> {p.drawOval(8,3,8,8);p.drawArc(4,12,16,13,0,180);}
                    case "lock" -> {p.drawRoundRect(5,10,14,11,3,3);p.drawArc(8,3,8,12,0,180);p.drawLine(12,14,12,17);}
                    case "arrow" -> {p.drawLine(4,12,20,12);p.drawLine(14,6,20,12);p.drawLine(14,18,20,12);}
                    default -> {Path2D a=new Path2D.Double();a.moveTo(2,12);a.quadTo(12,-1,22,12);a.quadTo(12,25,2,12);p.draw(a);p.drawOval(9,9,6,6);if(tipo.equals("eye-off"))p.drawLine(3,3,21,21);}
                }p.dispose();
            }
        };
    }
}
