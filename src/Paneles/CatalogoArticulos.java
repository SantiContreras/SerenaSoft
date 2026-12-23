package Paneles;

import Configuracion.conexion;
import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

/** Snapshot de lectura. Los textos de búsqueda se preparan fuera del hilo gráfico. */
final class CatalogoArticulos {
    record Fila(int id,String interno,String barras,String nombre,String categoria,BigDecimal costo,BigDecimal precio,
                BigDecimal stock,String estado,String refs,String[] indice) {
        Fila(int id,String interno,String barras,String nombre,String categoria,BigDecimal costo,BigDecimal precio,BigDecimal stock,String estado,String refs){
            this(id,interno,barras,nombre,categoria,costo,precio,stock,estado,refs,new String[]{normal(interno),normal(barras),normal(nombre),normal(refs)});
        }
        boolean coincide(String q){if(q.isEmpty())return true;for(String s:indice)if(s.contains(q))return true;return false;}
        Object valor(int c){return switch(c){case 0->id;case 1->interno;case 2->barras;case 3->nombre;case 4->categoria;case 5->costo;case 6->precio;case 7->stock;case 8->estado;case 9->refs;default->null;};}
    }
    final List<String> categorias;final List<Fila> filas;
    CatalogoArticulos(List<String> c,List<Fila> f){categorias=List.copyOf(c);filas=List.copyOf(f);}
    static String normal(String s){return String.valueOf(s).toLowerCase(Locale.ROOT);}
    static CatalogoArticulos consultar()throws SQLException{
        long inicio=System.nanoTime();List<String> cats=new ArrayList<>();List<Fila> filas=new ArrayList<>();
        try(Connection cn=conexion.getConexion()){
            try(PreparedStatement ps=cn.prepareStatement("SELECT id_categoria,nombre FROM categoria ORDER BY nombre");ResultSet rs=ps.executeQuery()){
                while(rs.next()){String n=rs.getString(2);if(n!=null&&!cats.contains(n))cats.add(n);}
            }
            String sql="SELECT p.id_producto,p.codigo,p.codigo_barra,p.nombre,COALESCE(c.nombre,'Sin categoría'),p.precio_compra,p.precio_venta,COALESCE(s.stock,0),p.activo,e.refs FROM producto p LEFT JOIN categoria c ON c.id_categoria=p.id_categoria LEFT JOIN (SELECT id_producto,SUM(cantidad) stock FROM stock_producto GROUP BY id_producto) s ON s.id_producto=p.id_producto LEFT JOIN (SELECT id_producto,GROUP_CONCAT(DISTINCT codigo_pdf SEPARATOR ' | ') refs FROM factura_pdf_equivalencia GROUP BY id_producto) e ON e.id_producto=p.id_producto ORDER BY p.nombre";
            try(PreparedStatement ps=cn.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
                while(rs.next()){String b=rs.getString(3);filas.add(new Fila(rs.getInt(1),rs.getString(2),b==null||b.isBlank()?"Sin asignar":b,rs.getString(4),rs.getString(5),rs.getBigDecimal(6),rs.getBigDecimal(7),rs.getBigDecimal(8),rs.getBoolean(9)?"Activo":"Inactivo",rs.getString(10)));}
            }
        }
        System.out.printf("[PERF] Artículos: %d filas, %.1f ms%n",filas.size(),(System.nanoTime()-inicio)/1e6);
        return new CatalogoArticulos(cats,filas);
    }
}
