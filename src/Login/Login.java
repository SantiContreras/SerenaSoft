package Login;

import Principal.PanelPrincipal;
import java.awt.Dimension;
import java.awt.Toolkit;
import javax.swing.*;
import services.LoginService;
import services.ResultadoLogin;
import sesion.SesionUsuario;
import util.ConfiguracionVisual;

/** Ventana de acceso. Conserva el servicio y las reglas de autenticación existentes. */
public class Login extends JFrame {
    private final LoginPremiumPanel pantalla;

    public Login() {
        super("Serena Soft - Iniciar sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(ConfiguracionVisual.iconosVentana());
        pantalla = new LoginPremiumPanel(this::iniciarSesion, this::ayuda);
        setContentPane(pantalla);
        pack();
        setMinimumSize(new Dimension(900, 570));
        Dimension disponible = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(getWidth(), disponible.width - 24),
                Math.min(getHeight(), disponible.height - 60));
        setLocationRelativeTo(null);
        SwingUtilities.invokeLater(pantalla::enfocarUsuario);
    }

    private void iniciarSesion(String usuario, String password) {
        ResultadoLogin resultado = new LoginService().login(usuario, password);
        if (!resultado.isCorrecto()) {
            pantalla.mostrarError(resultado.getMensaje());
            return;
        }
        SesionUsuario.iniciarSesion(resultado.getUsuario());
        PanelPrincipal principal = new PanelPrincipal();
        principal.setLocationRelativeTo(null);
        principal.setVisible(true);
        dispose();
    }

    private void ayuda() {
        JOptionPane.showMessageDialog(this,
                "Si olvidaste tu contraseña, contactá al administrador del sistema.",
                "Ayuda de acceso", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
            System.out.println("No se pudo cargar el LookAndFeel.");
        }
        SwingUtilities.invokeLater(() -> new Login().setVisible(true));
    }
}
