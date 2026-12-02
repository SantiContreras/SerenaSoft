package Dialogos;
import model.*;import services.*;import java.awt.*;import java.math.*;
final class DialogoConversionCompra {
 static BigDecimal revisar(Component owner,FacturaPdf.Linea l,Producto p)throws Exception{
 if(p.getUnidadVenta()==null)throw new IllegalArgumentException("Configurá primero cómo se controla el producto en el catálogo.");
 String u=PresentacionPdf.normalizar(p.getUnidadVenta().getCodigo());if(!"UN".equals(u)&&!"KG".equals(u))throw new IllegalArgumentException("La unidad del catálogo requiere revisión: "+u);
 var r=PresentacionCompraUI.pedir(owner,l,u,PresentacionPdf.factorPara(l.unidad,l.descripcion,u),false);return r==null?null:r.factor();
 }
}
