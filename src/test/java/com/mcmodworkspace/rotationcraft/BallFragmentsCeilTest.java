package com.mcmodworkspace.rotationcraft;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 2.0.1.9 组合球数值类词条向上取整 */
class BallFragmentsCeilTest {

    private static String read(String rel) throws Exception {
        return Files.readString(Path.of(rel), StandardCharsets.UTF_8);
    }

    private static BallFragments.Fragment f(double v, double transmute, double nurture, double stick) {
        return new BallFragments.Fragment(v, v, 0, 0, v, transmute,
                false, false, false, v, false, false, false, v, v, 0, v,
                false, false, false, v, nurture, v, stick, v, 0);
    }

    @Test
    @DisplayName("2.0.1.9：ceilValue 向上取整与浮点误差容差")
    void ceilValueCases() {
        assertEquals(0.0D, BallFragments.ceilValue(0.0D), 1.0E-9D);
        assertEquals(1.0D, BallFragments.ceilValue(0.25D), 1.0E-9D);
        assertEquals(1.0D, BallFragments.ceilValue(0.75D), 1.0E-9D);
        assertEquals(2.0D, BallFragments.ceilValue(1.25D), 1.0E-9D);
        assertEquals(3.0D, BallFragments.ceilValue(2.5D), 1.0E-9D);
        assertEquals(6.0D, BallFragments.ceilValue(5.5D), 1.0E-9D);
        assertEquals(3.0D, BallFragments.ceilValue(3.0D + 1.0E-12D), 1.0E-9D);
        assertEquals(4.0D, BallFragments.ceilValue(3.0D + 1.0E-5D), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.9：二合一全部数值类词条向上取整，概率类保持小数")
    void pairAllNumericFieldsCeil() {
        BallFragments.Fragment sum = BallFragments.combinePair(
                f(0.25D, 0.1D, 0.25D, 0.25D), f(0.25D, 0.2D, 0.25D, 0.25D));
        for (double v : new double[]{sum.toughness(), sum.sense(), sum.magnet(), sum.wisdom(),
                sum.shock(), sum.penetration(), sum.breaker(), sum.bee(), sum.snowball(), sum.hellfire()}) {
            assertEquals(1.0D, v, 1.0E-9D);
        }
        assertEquals(0.30000000000000004D, sum.transmute(), 1.0E-9D);
        assertEquals(0.5D, sum.nurture(), 1.0E-9D);
        assertEquals(0.5D, sum.stick(), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.9：四合一全部数值类词条向上取整，概率类保持小数")
    void quadAllNumericFieldsCeil() {
        BallFragments.Fragment q = f(0.4D, 0.1D, 0.25D, 0.25D);
        BallFragments.Fragment sum = BallFragments.combineQuad(q, q, q, q);
        for (double v : new double[]{sum.toughness(), sum.sense(), sum.magnet(), sum.wisdom(),
                sum.shock(), sum.penetration(), sum.breaker(), sum.bee(), sum.snowball(), sum.hellfire()}) {
            assertEquals(2.0D, v, 1.0E-9D);
        }
        assertEquals(0.4D, sum.transmute(), 1.0E-9D);
        assertEquals(1.0D, sum.nurture(), 1.0E-9D);
        assertEquals(1.0D, sum.stick(), 1.0E-9D);
    }

    @Test
    @DisplayName("2.0.1.9：组合球源码契约与无组合取整 Math.floor")
    void ceilSourceContract() throws Exception {
        String s = read("src/main/java/com/mcmodworkspace/rotationcraft/BallFragments.java");
        assertTrue(s.contains("public static double ceilValue"));
        assertTrue(s.contains("withDamage((float) ceilValue(damage))"));
        assertTrue(s.contains("withWeight((int) ceilValue(weight))"));
        assertTrue(s.contains("withBounce((int) ceilValue(bounce))"));
        assertTrue(s.contains("withChargeLevels((int) ceilValue(charge))"));
        assertTrue(s.contains("withInaccuracy((float) ceilValue(inaccuracy))"));
        int tough = s.indexOf("private static int toughAfterCombine");
        int toughEnd = s.indexOf("private static Fragment ceil", tough);
        assertTrue(tough > 0 && toughEnd > tough && s.substring(tough, toughEnd).contains("ceilValue(merged)"));
        assertFalse(s.contains("Math.floor("));
    }
}