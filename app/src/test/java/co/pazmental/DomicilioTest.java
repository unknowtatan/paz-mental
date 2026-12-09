package co.pazmental;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Calendar;
import java.util.TimeZone;

import org.junit.Test;

/** Duración libre del modo domicilio (1.6): regla de duración, formato y cierre otro día. */
public class DomicilioTest {

    private static final long MIN = 60_000L;
    private static final TimeZone BOGOTA = TimeZone.getTimeZone("America/Bogota");

    /** Instante del 8 de diciembre de 2026 a la hora dada, en Bogotá. */
    private static long a(int hora, int minuto) {
        Calendar c = Calendar.getInstance(BOGOTA);
        c.clear();
        c.set(2026, Calendar.DECEMBER, 8, hora, minuto, 0);
        return c.getTimeInMillis();
    }

    // --- Regla de duración válida (criterio 3)

    @Test public void duracion_valida_acepta_los_casos_del_acta() {
        assertTrue(Reglas.duracionValida(15));
        assertTrue(Reglas.duracionValida(225));
        assertTrue(Reglas.duracionValida(1440));
    }

    @Test public void duracion_valida_rechaza_los_casos_del_acta() {
        assertFalse(Reglas.duracionValida(0));
        assertFalse(Reglas.duracionValida(10));
        assertFalse(Reglas.duracionValida(1445));
        assertFalse(Reglas.duracionValida(1455));
        assertFalse(Reglas.duracionValida(-15));
    }

    @Test public void maximo_es_24_horas_de_a_15_minutos() {
        assertEquals(1440, Reglas.DURACION_DOMICILIO_MAX_MIN);
        assertEquals(15, Reglas.PASO_DOMICILIO_MIN);
    }

    @Test public void los_cuatro_botones_rapidos_siguen_igual_y_son_validos() {
        assertArrayEquals(new int[]{15, 30, 60, 120}, Reglas.DURACIONES_DOMICILIO_MIN);
        for (int m : Reglas.DURACIONES_DOMICILIO_MIN) assertTrue(Reglas.duracionValida(m));
    }

    @Test public void duracion_usable_cae_a_30_si_la_guardada_no_es_valida() {
        assertEquals(225, Reglas.duracionUsable(225));
        assertEquals(1440, Reglas.duracionUsable(1440));
        assertEquals(30, Reglas.duracionUsable(0));
        assertEquals(30, Reglas.duracionUsable(10));
        assertEquals(30, Reglas.duracionUsable(1455));
    }

    // --- Formato de duración (criterio 3)

    @Test public void formato_de_los_casos_del_acta() {
        assertEquals("15 min", Textos.duracion(15));
        assertEquals("1 h", Textos.duracion(60));
        assertEquals("3 h 45 min", Textos.duracion(225));
        assertEquals("24 h", Textos.duracion(1440));
    }

    @Test public void formato_no_trunca_los_minutos() {
        // La etiqueta de la 1.5 decía «3 h» para 225 min.
        assertFalse("3 h".equals(Textos.duracion(225)));
        assertEquals("23 h 45 min", Textos.duracion(1425));
        assertEquals("1 h 15 min", Textos.duracion(75));
    }

    @Test public void formato_de_los_botones_rapidos() {
        String[] esperadas = {"15 min", "30 min", "1 h", "2 h"};
        for (int i = 0; i < esperadas.length; i++) {
            assertEquals(esperadas[i], Textos.duracion(Reglas.DURACIONES_DOMICILIO_MIN[i]));
        }
    }

    // --- Cierre otro día (criterio 4)

    @Test public void cierre_el_mismo_dia_no_es_otro_dia() {
        long ahora = a(10, 0);
        assertFalse(Reglas.cierraOtroDia(ahora, ahora + 225 * MIN, BOGOTA));
        long tarde = a(23, 30);
        assertFalse(Reglas.cierraOtroDia(tarde, tarde + 15 * MIN, BOGOTA));
    }

    @Test public void cierre_despues_de_medianoche_es_otro_dia() {
        long ahora = a(22, 0);
        assertTrue(Reglas.cierraOtroDia(ahora, ahora + 180 * MIN, BOGOTA));
        long casi = a(23, 45);
        assertTrue(Reglas.cierraOtroDia(casi, casi + 15 * MIN, BOGOTA)); // 00:00 en punto
    }

    @Test public void veinticuatro_horas_desde_medianoche_es_otro_dia() {
        long ahora = a(0, 0);
        assertTrue(Reglas.cierraOtroDia(ahora, ahora + 1440 * MIN, BOGOTA));
        assertFalse(Reglas.cierraOtroDia(ahora, ahora + 1425 * MIN, BOGOTA)); // 23:45 del mismo día
    }

    @Test public void otro_dia_depende_de_la_zona_horaria() {
        // 18:30 en Bogotá (23:30 UTC) + 1 h = 19:30 en Bogotá (mismo día), pero 00:30 del día siguiente en UTC.
        long ahora = a(18, 30);
        assertFalse(Reglas.cierraOtroDia(ahora, ahora + 60 * MIN, BOGOTA));
        assertTrue(Reglas.cierraOtroDia(ahora, ahora + 60 * MIN, TimeZone.getTimeZone("UTC")));
    }

    @Test public void texto_de_cierre_dice_hasta_las_el_mismo_dia() {
        long ahora = a(10, 0);
        String s = Textos.hastaCierre(ahora + 225 * MIN, ahora, BOGOTA);
        assertTrue(s, s.startsWith("hasta las 1:45"));
        assertFalse(s, s.contains("mañana"));
    }

    @Test public void texto_de_cierre_dice_manana_a_las_si_cierra_otro_dia() {
        long ahora = a(0, 0);
        String s = Textos.hastaCierre(ahora + 1440 * MIN, ahora, BOGOTA);
        assertTrue(s, s.startsWith("hasta mañana a las 12:00"));
        long noche = a(22, 0);
        String t = Textos.hastaCierre(noche + 180 * MIN, noche, BOGOTA);
        assertTrue(t, t.startsWith("hasta mañana a las 1:00"));
    }
}
