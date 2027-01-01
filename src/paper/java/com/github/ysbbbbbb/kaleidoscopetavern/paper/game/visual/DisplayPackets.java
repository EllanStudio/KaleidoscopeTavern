package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.visual;

import net.momirealms.craftengine.core.plugin.network.NetWorkUser;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

/** CraftEngine 26.12.3 changed its packet API after the last published Maven build. */
public final class DisplayPackets {
    private static final MethodHandle SINGLE = bindSingle(NetWorkUser.class);
    private static final MethodHandle BATCH = bindBatch(NetWorkUser.class);

    private DisplayPackets() {
    }

    // Resolve once against the runtime interface. Do not link either generation's
    // removed methods into the display classes or reflect on each viewer update.
    static MethodHandle bindSingle(Class<?> user) {
        return resolve(user, "sendPacket", "sendPacket", Object.class);
    }

    static MethodHandle bindBatch(Class<?> user) {
        return resolve(user, "sendBundlePacket", "sendPackets", List.class);
    }

    private static MethodHandle resolve(Class<?> user, String current, String legacy, Class<?> payload) {
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        try {
            try {
                return lookup.findVirtual(user, current, MethodType.methodType(void.class, payload));
            } catch (NoSuchMethodException legacyApi) {
                MethodHandle method = lookup.findVirtual(user, legacy,
                        MethodType.methodType(void.class, payload, boolean.class));
                return MethodHandles.insertArguments(method, 2, false);
            }
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Unsupported CraftEngine packet API: " + current, failure);
        }
    }

    public static void send(NetWorkUser player, Object packet) {
        try {
            SINGLE.invokeExact(player, packet);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not send display packet", failure);
        }
    }

    public static void sendAll(NetWorkUser player, List<?> packets) {
        if (packets.isEmpty()) {
            return;
        }
        try {
            BATCH.invokeExact(player, packets);
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new IllegalStateException("Could not send display packets", failure);
        }
    }
}
