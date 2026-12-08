package dev.lpextras.visual;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MovementsTest {

    @Test
    void builtinsPresent() {
        List<String> ids = Movements.ids();
        assertTrue(ids.containsAll(List.of(
                "STATIC", "HORIZONTAL", "VERTICAL", "ORBITAL", "PULSE", "ROTATE",
                "FLOAT", "SWEEP", "BOUNCE", "CIRCULAR", "FADE", "SPIRAL", "FALL")));
        assertTrue(ids.size() >= 13);
    }

    @Test
    void evalNeverProducesNonFinite() {
        MovementFrame f = new MovementFrame();
        for (String id : Movements.ids()) {
            for (double p = 0; p < 1; p += 0.05) {
                Movements.eval(id, p, 0.8, f);
                double[] all = {f.sx, f.sy, f.sz, f.wx, f.wy, f.wz, f.scale, f.alpha, f.spin};
                for (double d : all) {
                    assertTrue(Double.isFinite(d), id + " gerou " + d + " em fase " + p);
                }
            }
        }
    }

    @Test
    void staticStaysAtOrigin() {
        MovementFrame f = new MovementFrame();
        Movements.eval("STATIC", 0.5, 1.0, f);
        assertEquals(0, f.sx, 1e-9);
        assertEquals(0, f.sy, 1e-9);
        assertEquals(0, f.wz, 1e-9);
    }

    @Test
    void orbitalTracesCircle() {
        MovementFrame f = new MovementFrame();
        Movements.eval("ORBITAL", 0.0, 1.0, f);
        assertEquals(1.0, f.wx, 1e-9);
        assertEquals(0.0, f.wz, 1e-9);
        Movements.eval("ORBITAL", 0.25, 1.0, f);
        assertEquals(0.0, f.wx, 1e-9);
        assertEquals(1.0, f.wz, 1e-9);
    }

    @Test
    void sweepHidesAtEnd() {
        MovementFrame f = new MovementFrame();
        Movements.eval("SWEEP", 0.95, 1.0, f);
        assertTrue(f.scale == 0.0, "sweep deve sumir no fim do ciclo");
        assertTrue(f.jump, "sweep marca jump para voltar invisível");
    }

    @Test
    void autoDistance() {
        assertTrue(Movements.autoDistance("HORIZONTAL", 2.0) > 2.0);
        assertTrue(Movements.autoDistance("ORBITAL", 2.0) > 0);
        assertEquals(0.0, Movements.autoDistance("STATIC", 2.0), 1e-9);
    }

    @Test
    void describeKnownAndUnknown() {
        assertNotNull(Movements.describe("HORIZONTAL"));
        assertEquals("?", Movements.describe("NAO_EXISTE"));
    }

    @Test
    void customRegisterAndUnregister() {
        Movements.register("ZIGZAG", (phase, dist, f) -> f.sx = dist * (2 * phase - 1));
        assertTrue(Movements.ids().contains("ZIGZAG"));
        assertTrue(Movements.describe("ZIGZAG").contains("personalizado"));

        MovementFrame f = new MovementFrame();
        Movements.eval("ZIGZAG", 0.5, 1.0, f);
        assertEquals(0.0, f.sx, 1e-9);

        Movements.unregister("ZIGZAG");
        assertFalse(Movements.ids().contains("ZIGZAG"));
    }
}
