package services;
/** Notificación de una fase real. El contador no representa un commit. */
@FunctionalInterface
public interface ProgresoRecepcion {
 void actualizar(String fase,int hechos,int total);
 ProgresoRecepcion NULO=(fase,hechos,total)->{};
}
