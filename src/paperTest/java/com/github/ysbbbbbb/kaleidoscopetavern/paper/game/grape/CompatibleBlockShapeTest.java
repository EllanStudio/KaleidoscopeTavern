package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.grape;

import net.momirealms.craftengine.core.block.BlockShape;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** Run this same compiled adapter against both published BlockShape interfaces. */
class CompatibleBlockShapeTest {
    @Test
    void routesKnownStatesAndDelegatesAllOtherArgumentsUnchanged() throws Exception {
        Object known = new Object();
        Object unknown = new Object();
        Object owner = new Object();
        Object level = new Object();
        Object pos = new Object();
        Object context = new Object();
        AtomicInteger delegated = new AtomicInteger();
        BlockShape original = (BlockShape) Proxy.newProxyInstance(BlockShape.class.getClassLoader(),
                new Class<?>[]{BlockShape.class}, (proxy, method, args) -> {
                    assertSame(owner, args[0]);
                    Object[] values = args.length == 2 ? (Object[]) args[1] : Arrays.copyOfRange(args, 1, args.length);
                    assertArrayEquals(method.getName().equals("getSupportShape")
                            ? new Object[]{unknown, level, pos} : new Object[]{unknown, level, pos, context}, values);
                    delegated.incrementAndGet();
                    return method.getName();
                });
        BlockShape adapter = new CompatibleBlockShape(original) {
            @Override
            Object resolve(Object state, boolean selection) {
                return state == known ? (selection ? "outline" : "collision") : null;
            }
        };
        for (Method method : BlockShape.class.getDeclaredMethods()) {
            boolean support = method.getName().equals("getSupportShape");
            for (Object state : new Object[]{known, unknown}) {
                Object[] args = support ? new Object[]{state, level, pos} : new Object[]{state, level, pos, context};
                Object[] call = method.getParameterCount() == 2 ? new Object[]{owner, args}
                        : support ? new Object[]{owner, state, level, pos}
                                  : new Object[]{owner, state, level, pos, context};
                Object expected = state == unknown ? method.getName()
                        : method.getName().equals("getShape") ? "outline" : "collision";
                assertEquals(expected, method.invoke(adapter, call));
            }
        }
        assertEquals(3, delegated.get());
    }
}
