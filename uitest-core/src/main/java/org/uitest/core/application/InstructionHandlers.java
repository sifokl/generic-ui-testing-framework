package org.uitest.core.application;

import org.uitest.core.domain.Instruction;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class InstructionHandlers {
    private final Map<Class<?>, InstructionHandler<?>> handlers;

    public InstructionHandlers(List<InstructionHandler<?>> entries) {
        var index = new HashMap<Class<?>, InstructionHandler<?>>();
        for (var entry : entries) {
            if (index.put(entry.key(), entry) != null)
                throw new IllegalStateException("Duplicate instruction handler");
        }
        if (!index.keySet().equals(Set.of(Instruction.class.getPermittedSubclasses())))
            throw new IllegalStateException("Incomplete instruction registry");
        handlers = Map.copyOf(index);
    }

    private interface Action<T> {
        void apply(T instruction, BrowserSession session) throws BrowserSession.Failure;
    }

    private static <T extends Instruction> InstructionHandler<T> action(
            Class<T> type, Action<T> action) {
        return new InstructionHandler<>() {
            public Class<T> key() {
                return type;
            }

            public Diagnostic handle(T value, BrowserSession session, DiagnosticContext context)
                    throws BrowserSession.Failure {
                action.apply(value, session);
                return null;
            }
        };
    }

    public static List<InstructionHandler<?>> defaults(BoundedPolling clock) {
        return List.of(
                action(Instruction.Navigate.class, (v, s) -> s.navigate(v.url())),
                action(Instruction.Input.class, (v, s) -> s.replaceText(v.locator(), v.value())),
                action(Instruction.Click.class, (v, s) -> s.click(v.locator())),
                new AssertHandler(clock));
    }

    Diagnostic dispatch(Instruction value, BrowserSession session, DiagnosticContext context)
            throws BrowserSession.Failure, InterruptedException {
        return invoke(handlers.get(value.getClass()), value, session, context);
    }

    private static <T extends Instruction> Diagnostic invoke(
            InstructionHandler<T> handler,
            Instruction value,
            BrowserSession session,
            DiagnosticContext context)
            throws BrowserSession.Failure, InterruptedException {
        return handler.handle(handler.key().cast(value), session, context);
    }
}
