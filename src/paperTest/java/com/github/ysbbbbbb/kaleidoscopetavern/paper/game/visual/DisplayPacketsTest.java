package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.visual;

import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DisplayPacketsTest {
    static final class Legacy {
        final List<Object> log = new ArrayList<>();

        public void sendPacket(Object packet, boolean immediately) {
            assertFalse(immediately);
            log.add(packet);
        }

        public void sendPackets(List<?> packets, boolean immediately) {
            assertFalse(immediately);
            log.addAll(packets);
        }
    }

    // NetWorkUser as of 26.12.3 (611f0bf1), including the overloaded bundle method.
    static final class Current {
        final List<Object> log = new ArrayList<>();

        public void sendPacket(Object packet) {
            log.add(packet);
        }

        public void sendBundlePacket(Object alreadyBundled) {
            fail("The List overload must be selected");
        }

        public void sendBundlePacket(List<?> packets) {
            log.addAll(packets);
        }
    }

    private static void sendExample(Object user) throws Throwable {
        MethodHandle single = DisplayPackets.resolve(user.getClass(), "sendPacket", "sendPacket", Object.class);
        MethodHandle batch = DisplayPackets.resolve(user.getClass(), "sendBundlePacket", "sendPackets", List.class);
        single.invoke(user, "remove");
        batch.invoke(user, List.of("spawn", "metadata"));
    }

    @Test
    void bindsBothPacketApisAndPreservesOrder() throws Throwable {
        Legacy legacy = new Legacy();
        Current current = new Current();
        sendExample(legacy);
        sendExample(current);
        assertEquals(List.of("remove", "spawn", "metadata"), legacy.log);
        assertEquals(legacy.log, current.log);
    }
}
