package dev.lpextras.visual;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobSpecTest {

    @Test
    void behaviorParse() {
        assertEquals(MobSpec.Behavior.FLOAT, MobSpec.Behavior.parse("float", MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.COMPANION, MobSpec.Behavior.parse("ACCOMPANY", MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.COMPANION, MobSpec.Behavior.parse("FOLLOW", MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.ROTATE, MobSpec.Behavior.parse("SPIN", MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.STATIC, MobSpec.Behavior.parse("STATIC", MobSpec.Behavior.FLOAT));
        assertEquals(MobSpec.Behavior.STATIC, MobSpec.Behavior.parse(null, MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.STATIC, MobSpec.Behavior.parse("  ", MobSpec.Behavior.STATIC));
        assertEquals(MobSpec.Behavior.STATIC, MobSpec.Behavior.parse("INVALIDO", MobSpec.Behavior.STATIC));
    }

    @Test
    void orientationParse() {
        assertEquals(MobSpec.Orientation.PLAYER, MobSpec.Orientation.parse("player", MobSpec.Orientation.FIXED));
        assertEquals(MobSpec.Orientation.VIEWER, MobSpec.Orientation.parse("VIEWER", MobSpec.Orientation.FIXED));
        assertEquals(MobSpec.Orientation.FIXED, MobSpec.Orientation.parse("INVALIDO", MobSpec.Orientation.FIXED));
        assertEquals(MobSpec.Orientation.FIXED, MobSpec.Orientation.parse(null, MobSpec.Orientation.FIXED));
    }

    @Test
    void visibilityParse() {
        assertEquals(MobSpec.Visibility.DEFAULT, MobSpec.Visibility.parse("default", MobSpec.Visibility.SELF));
        assertEquals(MobSpec.Visibility.OTHERS, MobSpec.Visibility.parse("OTHERS", MobSpec.Visibility.DEFAULT));
        assertEquals(MobSpec.Visibility.SELF, MobSpec.Visibility.parse("self", MobSpec.Visibility.DEFAULT));
        assertEquals(MobSpec.Visibility.PERMISSION, MobSpec.Visibility.parse("permission", MobSpec.Visibility.DEFAULT));
        assertEquals(MobSpec.Visibility.SELF, MobSpec.Visibility.parse("INVALIDO", MobSpec.Visibility.SELF));
        assertEquals(MobSpec.Visibility.SELF, MobSpec.Visibility.parse(null, MobSpec.Visibility.SELF));
    }

    @Test
    void visibilityValuesAreComplete() {
        assertEquals(4, MobSpec.Visibility.values().length);
        assertEquals(6, MobSpec.Behavior.values().length);
        assertEquals(4, MobSpec.Orientation.values().length);
    }
}
