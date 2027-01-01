package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.grape;

import net.momirealms.craftengine.core.block.BlockShape;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * CE 26.9 passes the NMS arguments in an array. CE 26.12 passes them individually.
 * Only an unrecognized state needs a call back to the original CE shape.
 */
abstract class CompatibleBlockShape implements BlockShape {
    final BlockShape original;

    CompatibleBlockShape(BlockShape original) {
        this.original = original;
    }

    abstract Object resolve(Object state, boolean selection);

    @Override
    public Object getShape(Object block, Object state, Object level, Object pos, Object context) {
        Object shape = resolve(state, true);
        return shape != null ? shape : Query.SELECTION.delegate(original, block, state, level, pos, context);
    }

    @Override
    public Object getCollisionShape(Object block, Object state, Object level, Object pos, Object context) {
        Object shape = resolve(state, false);
        return shape != null ? shape : Query.COLLISION.delegate(original, block, state, level, pos, context);
    }

    @Override
    public Object getSupportShape(Object block, Object state, Object level, Object pos) {
        Object shape = resolve(state, false);
        return shape != null ? shape : Query.SUPPORT.delegate(original, block, state, level, pos);
    }

    // Keep the exact descriptors used by CE 26.9.2, including the original argument array.
    public Object getShape(Object block, Object[] args) {
        Object shape = resolve(args[0], true);
        return shape != null ? shape : Query.SELECTION.delegate(original, block, args);
    }

    public Object getCollisionShape(Object block, Object[] args) {
        Object shape = resolve(args[0], false);
        return shape != null ? shape : Query.COLLISION.delegate(original, block, args);
    }

    public Object getSupportShape(Object block, Object[] args) {
        Object shape = resolve(args[0], false);
        return shape != null ? shape : Query.SUPPORT.delegate(original, block, args);
    }

    private enum Query {
        SELECTION("getShape", 4), COLLISION("getCollisionShape", 4), SUPPORT("getSupportShape", 3);

        private final MethodHandle method;

        Query(String name, int argumentCount) {
            method = bind(name, argumentCount);
        }

        private static MethodHandle bind(String name, int argumentCount) {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            try {
                try {
                    return lookup.findVirtual(BlockShape.class, name, MethodType.genericMethodType(argumentCount + 1))
                            .asSpreader(Object[].class, argumentCount);
                } catch (NoSuchMethodException legacy) {
                    return lookup.findVirtual(BlockShape.class, name,
                            MethodType.methodType(Object.class, Object.class, Object[].class));
                }
            } catch (ReflectiveOperationException failure) {
                throw new IllegalStateException("Unsupported CraftEngine BlockShape method: " + name, failure);
            }
        }

        Object delegate(BlockShape original, Object block, Object... args) {
            try {
                return method.invokeExact(original, block, args);
            } catch (RuntimeException | Error failure) {
                throw failure;
            } catch (Throwable failure) {
                throw new IllegalStateException("Could not query the original CraftEngine shape", failure);
            }
        }
    }
}
