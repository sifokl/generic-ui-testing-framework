package org.uitest.cli;

import org.uitest.core.application.ExecutionResult;
import org.uitest.core.domain.EntityIdentity;

import java.io.PrintStream;
import java.util.Locale;

public final class DiagnosticRenderer {
    public static int render(ExecutionResult result, PrintStream out, PrintStream err) {
        out.println(result.outcome());
        for (var d : result.diagnostics()) {
            var line = new StringBuilder("category=").append(d.category());
            var c = d.context();
            if (c.selectedFile()) line.append(" file=selected-file");
            if (c.location() != null)
                line.append(" location=").append(c.location().isEmpty() ? "$" : c.location());
            if (c.position() != null)
                line.append(" line=")
                        .append(c.position().line())
                        .append(" column=")
                        .append(c.position().column());
            label(line, "suite", c.suite());
            label(line, "scenario", c.scenario());
            label(line, "step", c.step());
            if (c.operation() != null)
                line.append(" operation=").append(c.operation().name().toLowerCase(Locale.ROOT));
            if (c.instruction() != null) line.append(" instruction=").append(c.instruction());
            line.append(" reason=\"").append(d.reason().text()).append('"');
            if (d.urlDifference() != null) {
                var difference = d.urlDifference();
                line.append(" expected=\"")
                        .append(difference.expected())
                        .append("\" observed=\"")
                        .append(difference.observed())
                        .append('"');
                if (difference.expected().equals(difference.observed()))
                    line.append(" differing=").append(difference.differingComponents());
            }
            if (d.originalOutcome() != null) line.append(" original=").append(d.originalOutcome());
            err.println(line);
        }
        out.flush();
        err.flush();
        return switch (result.outcome()) {
            case PASSED -> 0;
            case ASSERTION_FAILED -> 1;
            case INVALID_INPUT -> 2;
            case TECHNICAL_ERROR -> 3;
        };
    }

    private static void label(StringBuilder line, String key, EntityIdentity label) {
        if (label == null) return;
        line.append(' ').append(key).append("=\"");
        (label.id() + " / " + label.name())
                .codePoints()
                .forEach(
                        cp -> {
                            if (cp == '"' || cp == '\\') line.append('\\').appendCodePoint(cp);
                            else if (Character.isISOControl(cp)
                                    || Character.getType(cp) == Character.FORMAT
                                    || cp == 0x2028
                                    || cp == 0x2029)
                                line.append(String.format(Locale.ROOT, "\\u%04x", cp));
                            else line.appendCodePoint(cp);
                        });
        line.append('"');
    }
}
