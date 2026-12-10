package com.sqc.nuclearsq.compat.reg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * NeoForge mod event bus stand-in. Registers record themselves via DeferredRegister.register(bus);
 * other mod-bus listeners (capabilities, key mappings, ...) are kept and run when NuclearSQ posts the matching compat event.
 */
public final class IEventBus {
    public static final IEventBus MOD = new IEventBus();
    private final List<Consumer<Object>> listeners = new ArrayList<>();
    private IEventBus() {}

    @SuppressWarnings("unchecked")
    public <E> void addListener(Consumer<E> listener) { listeners.add((Consumer<Object>) listener); }
    @SuppressWarnings("unchecked")
    public <E> void addListener(Class<E> type, Consumer<E> listener) { listeners.add(e -> { if (type.isInstance(e)) listener.accept((E) e); }); }
    public void register(Object target) {}

    /** run every listener whose parameter type accepts the event (lambdas erase it, so a mismatching one throws CCE at its first line) */
    public <E> E post(E event) {
        for (Consumer<Object> l : listeners) {
            try { l.accept(event); }
            catch (ClassCastException e) {
                StackTraceElement[] st = e.getStackTrace();
                // the mismatch is thrown by the (hidden) lambda proxy, so the top visible frame is this method; real errors are deeper
                boolean mismatch = st.length > 0 && st[0].getClassName().equals(IEventBus.class.getName()) && e.getMessage() != null && e.getMessage().contains(event.getClass().getName());
                if (!mismatch) throw e;
            }
        }
        return event;
    }
}
