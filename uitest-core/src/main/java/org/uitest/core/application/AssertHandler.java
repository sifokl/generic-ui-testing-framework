package org.uitest.core.application;

import static org.uitest.core.application.Diagnostic.Component;
import static org.uitest.core.application.Diagnostic.Reason;
import static org.uitest.core.application.Diagnostic.UrlDifference;

import org.uitest.core.domain.Instruction.Assert;
import org.uitest.core.domain.Instruction.AssertionType;
import org.uitest.core.domain.Instruction.ComparisonOperator;

import java.net.URI;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

final class AssertHandler implements InstructionHandler<Assert> {
    record Pair(AssertionType type, ComparisonOperator operator) {}

    interface Observation {
        String read(BrowserSession session) throws BrowserSession.Failure;
    }

    private record Binding(
            Observation observation,
            BiPredicate<String, String> matches,
            BiFunction<String, String, UrlDifference> difference) {}

    private final Map<Pair, Binding> bindings;
    private final BoundedPolling clock;

    AssertHandler(BoundedPolling clock) {
        this.clock = clock;
        bindings =
                Map.of(
                        new Pair(AssertionType.URL, ComparisonOperator.EQ),
                        new Binding(
                                BrowserSession::currentUrl,
                                String::equals,
                                AssertHandler::difference));
        for (var type : AssertionType.values())
            for (var op : ComparisonOperator.values())
                if (!bindings.containsKey(new Pair(type, op)))
                    throw new IllegalStateException("Missing assertion binding");
    }

    public Class<Assert> key() {
        return Assert.class;
    }

    public Diagnostic handle(Assert value, BrowserSession session, DiagnosticContext context)
            throws BrowserSession.Failure, InterruptedException {
        String expected = value.expected().value();
        var binding = bindings.get(new Pair(value.type(), value.operator()));
        String observed =
                clock.start(BoundedPolling.ASSERTION)
                        .poll(
                                () -> binding.observation().read(session),
                                valueRead -> binding.matches().test(expected, valueRead));
        if (binding.matches().test(expected, observed)) return null;
        if (observed == null) return new Diagnostic(Reason.COMMAND_FAILED, context);
        return new Diagnostic(
                Reason.URL_DIFFERED, context, binding.difference().apply(expected, observed), null);
    }

    private static UrlDifference difference(String expected, String observed) {
        URI a = URI.create(expected);
        String first = display(a, a);
        try {
            URI b = URI.create(observed);
            if (!("http".equalsIgnoreCase(b.getScheme())
                    || "https".equalsIgnoreCase(b.getScheme())))
                return new UrlDifference(
                        first, b.isAbsolute() ? "<non-http-url>" : "<unparseable-url>", Set.of());
            if (b.getHost() == null) return new UrlDifference(first, "<unparseable-url>", Set.of());
            var components = EnumSet.noneOf(Component.class);
            if (!Objects.equals(a.getScheme(), b.getScheme())) components.add(Component.SCHEME);
            if (!Objects.equals(a.getRawAuthority(), b.getRawAuthority()))
                components.add(Component.AUTHORITY);
            if (!Objects.equals(a.getRawPath(), b.getRawPath())) components.add(Component.PATH);
            if (!Objects.equals(a.getRawQuery(), b.getRawQuery())) components.add(Component.QUERY);
            if (!Objects.equals(a.getRawFragment(), b.getRawFragment()))
                components.add(Component.FRAGMENT);
            if (components.isEmpty()) components.add(Component.SPELLING);
            return new UrlDifference(first, display(b, a), components);
        } catch (IllegalArgumentException malformed) {
            return new UrlDifference(first, "<unparseable-url>", Set.of());
        }
    }

    private static boolean literalAuthority(URI uri) {
        int port = uri.getPort();
        return Set.of("localhost", "127.0.0.1", "[::1]").contains(uri.getHost())
                && uri.getRawUserInfo() == null
                && !uri.getRawAuthority().endsWith(":")
                && (port == -1 || port >= 1 && port <= 65535);
    }

    private static String display(URI uri, URI first) {
        String authority;
        if (literalAuthority(uri)) {
            authority = uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        } else {
            boolean firstOpaque =
                    literalAuthority(first)
                            || uri.getRawAuthority().equals(first.getRawAuthority());
            authority = firstOpaque ? "<authority-1>" : "<authority-2>";
        }
        String path =
                uri.getRawPath().isEmpty()
                        ? ""
                        : first.getRawPath().isEmpty()
                                        || uri.getRawPath().equals(first.getRawPath())
                                ? "/<path-1>"
                                : "/<path-2>";
        return uri.getScheme().toLowerCase(Locale.ROOT) + "://" + authority + path;
    }
}
