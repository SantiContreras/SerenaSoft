package Paneles;

import Configuracion.conexion;
import services.CajaService;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** Lecturas independientes de Swing. Sin escrituras ni cambios en los servicios comerciales. */
final class DashboardDatos {
    BigDecimal hoy=BigDecimal.ZERO, mes=BigDecimal.ZERO;
    int cantidadHoy,cantidadMes,bajo,sinStock,requierenReposicion;
    CajaService.Resumen caja;
    boolean errorCaja;
    final List<Object[]> ventas=new ArrayList<>(), productos=new ArrayList<>(), reposicion=new ArrayList<>();

    static DashboardDatos consultar() throws SQLException {
        DashboardDatos d=new DashboardDatos();
        long inicio=System.nanoTime();
        try(Connection c=conexion.getConexion()){
            // Conserva la definición histórica de ventas (no equivale a ingresos netos de devoluciones parciales).
            // Una misma lectura mensual calcula también el subconjunto correspondiente al día.
            String totales="SELECT COALESCE(SUM(CASE WHEN fecha>=CURDATE() AND fecha<CURDATE()+INTERVAL 1 DAY THEN total ELSE 0 END),0), "
                +"COUNT(CASE WHEN fecha>=CURDATE() AND fecha<CURDATE()+INTERVAL 1 DAY THEN 1 END), "
                +"COALESCE(SUM(total),0),COUNT(*) FROM venta WHERE estado IN ('FINALIZADA','DEVUELTA_PARCIAL') "
                +"AND fecha>=DATE_FORMAT(CURDATE(),'%Y-%m-01') AND fecha<DATE_FORMAT(CURDATE()+INTERVAL 1 MONTH,'%Y-%m-01')";
            try(PreparedStatement p=c.prepareStatement(totales);ResultSet r=p.executeQuery()){
                if(r.next()){d.hoy=decimal(r,1);d.cantidadHoy=r.getInt(2);d.mes=decimal(r,3);d.cantidadMes=r.getInt(4);}
            }
            String stock=" FROM producto p LEFT JOIN (SELECT id_producto,SUM(cantidad) cantidad FROM stock_producto GROUP BY id_producto) sp "
                +"ON sp.id_producto=p.id_producto WHERE p.activo=1 AND p.controla_stock=1 ";
            // Cuenta exclusivamente las filas que satisfacen el filtro de reposición.
            try(PreparedStatement p=c.prepareStatement("SELECT SUM(CASE WHEN COALESCE(sp.cantidad,0)<=0 THEN 1 ELSE 0 END), "
                +"SUM(CASE WHEN COALESCE(sp.cantidad,0)>0 AND COALESCE(sp.cantidad,0)<p.stock_minimo THEN 1 ELSE 0 END), "
                +"SUM(CASE WHEN COALESCE(sp.cantidad,0)<COALESCE(p.stock_minimo,0) THEN 1 ELSE 0 END)"+stock);
                ResultSet r=p.executeQuery()){
                if(r.next()){d.sinStock=r.getInt(1);d.bajo=r.getInt(2);d.requierenReposicion=r.getInt(3);}
            }
            String sqlReposicion="SELECT p.codigo,p.nombre,COALESCE(sp.cantidad,0),COALESCE(p.stock_minimo,0)"+stock
                +" AND COALESCE(sp.cantidad,0)<COALESCE(p.stock_minimo,0) "
                +"ORDER BY CASE WHEN COALESCE(sp.cantidad,0)<=0 THEN 0 ELSE 1 END,COALESCE(sp.cantidad,0) ASC,p.nombre ASC LIMIT 100";
            try(PreparedStatement p=c.prepareStatement(sqlReposicion);ResultSet r=p.executeQuery()){
                while(r.next()){
                    BigDecimal cantidad=decimal(r,3),minimo=decimal(r,4);
                    d.reposicion.add(new Object[]{r.getString(1),r.getString(2),cantidad,minimo,cantidad.signum()<=0?"SIN STOCK":"STOCK BAJO"});
                }
            }
            String recientes="SELECT v.numero_venta,DATE_FORMAT(v.fecha,'%d/%m %H:%i'),"
                +"COALESCE(NULLIF(TRIM(CONCAT(COALESCE(cl.nombre,''),' ',COALESCE(cl.apellido,''))),''),NULLIF(cl.razon_social,''),'Consumidor Final'),"
                +"COALESCE((SELECT GROUP_CONCAT(DISTINCT mp.nombre SEPARATOR ' + ') FROM venta_pago vp JOIN medio_pago mp ON mp.id_medio_pago=vp.id_medio_pago WHERE vp.id_venta=v.id_venta),'Sin pago'),v.total "
                +"FROM venta v LEFT JOIN cliente cl ON cl.id_cliente=v.id_cliente WHERE v.estado IN ('FINALIZADA','DEVUELTA_PARCIAL','DEVUELTA_TOTAL') "
                +"ORDER BY v.fecha DESC,v.id_venta DESC LIMIT 8";
            try(PreparedStatement p=c.prepareStatement(recientes);ResultSet r=p.executeQuery()){
                while(r.next())d.ventas.add(new Object[]{String.format("%08d",r.getLong(1)),r.getString(2),r.getString(3),r.getString(4),decimal(r,5)});
            }
            String ranking="SELECT vd.descripcion_producto,SUM(vd.cantidad),SUM(vd.subtotal) FROM venta_detalle vd JOIN venta v ON v.id_venta=vd.id_venta "
                +"WHERE v.estado IN ('FINALIZADA','DEVUELTA_PARCIAL') AND v.fecha>=DATE_FORMAT(CURDATE(),'%Y-%m-01') AND v.fecha<DATE_FORMAT(CURDATE()+INTERVAL 1 MONTH,'%Y-%m-01') "
                +"GROUP BY vd.id_producto,vd.descripcion_producto ORDER BY SUM(vd.cantidad) DESC LIMIT 8";
            try(PreparedStatement p=c.prepareStatement(ranking);ResultSet r=p.executeQuery()){
                while(r.next())d.productos.add(new Object[]{r.getString(1),decimal(r,2),decimal(r,3)});
            }
        }
        try{d.caja=new CajaService().obtenerResumen();}catch(Exception e){
            d.errorCaja=true;System.err.println("Dashboard: caja no disponible: "+e.getMessage());
        }
        if(Boolean.getBoolean("serena.dashboard.perf"))
            System.out.printf("[PERF] Dashboard: %.1f ms%n",(System.nanoTime()-inicio)/1e6);
        return d;
    }
    private static BigDecimal decimal(ResultSet r,int col)throws SQLException{
        BigDecimal n=r.getBigDecimal(col);return n==null?BigDecimal.ZERO:n;
    }
}
