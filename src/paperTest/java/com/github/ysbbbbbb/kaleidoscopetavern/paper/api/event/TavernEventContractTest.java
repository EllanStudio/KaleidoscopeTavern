package com.github.ysbbbbbb.kaleidoscopetavern.paper.api.event;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Modifier;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** EllanAchievements discovers these Bukkit events by class and method name. */
class TavernEventContractTest {
    @Test
    void preservesProductionEventDescriptors() throws ReflectiveOperationException {
        for (String event : List.of("Press", "Shake", "BarrelTap", "Drink")) {
            Class<?> type = Class.forName("com.github.ysbbbbbb.kaleidoscopetavern.paper.api.event.Tavern"
                    + event + "Event", false, getClass().getClassLoader());
            assertEquals(PlayerEvent.class, type.getSuperclass());
            assertAccessor(type, "getPlayer", Player.class);
            assertAccessor(type, "getHandlers", HandlerList.class);
            var handlers = type.getMethod("getHandlerList");
            assertTrue(Modifier.isStatic(handlers.getModifiers()));
            assertEquals(HandlerList.class, handlers.getReturnType());
            if (event.equals("Drink")) {
                type.getConstructor(Player.class, ItemStack.class);
                assertAccessor(type, "drink", ItemStack.class);
            } else {
                type.getConstructor(Player.class, Location.class, String.class, ItemStack.class);
                assertAccessor(type, "location", Location.class);
                assertAccessor(type, "recipeId", String.class);
                assertAccessor(type, "product", ItemStack.class);
            }
        }
    }

    private static void assertAccessor(Class<?> type, String name, Class<?> result) throws NoSuchMethodException {
        var method = type.getMethod(name);
        assertFalse(Modifier.isStatic(method.getModifiers()));
        assertEquals(result, method.getReturnType());
    }
}
