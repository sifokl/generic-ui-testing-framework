package org.uitest.yaml;

import static org.uitest.core.application.Diagnostic.Reason.BYTE_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.CODE_POINT_LIMIT;
import static org.uitest.core.application.Diagnostic.Reason.FILE_UNAVAILABLE;
import static org.uitest.core.application.Diagnostic.Reason.INTERNAL_FAULT;
import static org.uitest.core.application.Diagnostic.Reason.MALFORMED_YAML;

import org.snakeyaml.engine.v2.exceptions.MarkedYamlEngineException;
import org.snakeyaml.engine.v2.exceptions.YamlEngineException;
import org.uitest.core.application.DefinitionLoader;
import org.uitest.core.application.Diagnostic;
import org.uitest.core.application.DiagnosticContext;
import org.uitest.core.application.ExecutionResult;
import org.uitest.core.domain.TestDefinition;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SecureDirectoryStream;
import java.nio.file.StandardOpenOption;
import java.util.List;

public final class YamlDefinitionLoader implements DefinitionLoader {
    private static final int LIMIT = 1048576;
    private static final DiagnosticContext SOURCE =
            new DiagnosticContext(true, null, null, null, null, null, null, null);
    private final SchemaValidator schema = new SchemaValidator();
    private final Path authorizedRoot;

    public YamlDefinitionLoader() {
        this(null);
    }

    public YamlDefinitionLoader(Path authorizedRoot) {
        this.authorizedRoot = authorizedRoot;
    }

    public TestDefinition load(Path file) throws Failure {
        try {
            Path target = file.toRealPath();
            if (authorizedRoot != null && !target.startsWith(authorizedRoot.toRealPath()))
                throw failure(FILE_UNAVAILABLE, SOURCE);
            if (!Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS))
                throw failure(FILE_UNAVAILABLE, SOURCE);
            byte[] bytes;
            try (var in = openResolved(target)) {
                bytes = in.readNBytes(LIMIT + 1);
            }
            if (bytes.length > LIMIT) throw failure(BYTE_LIMIT, SOURCE);
            String text =
                    StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            if (text.startsWith("\uFEFF")) text = text.substring(1);
            if (text.codePointCount(0, text.length()) > LIMIT)
                throw failure(CODE_POINT_LIMIT, SOURCE);
            var reader = new YamlEventReader(text);
            var root = reader.read();
            schema.validate(root, reader);
            return new SemanticValidator().map(root, reader);
        } catch (MarkedYamlEngineException invalid) {
            var pos =
                    invalid.getProblemMark()
                            .map(
                                    m ->
                                            new DiagnosticContext.SourcePosition(
                                                    m.getLine() + 1, m.getColumn() + 1))
                            .orElse(null);
            throw failure(
                    MALFORMED_YAML,
                    new DiagnosticContext(true, null, null, null, null, pos, null, null));
        } catch (CharacterCodingException | YamlEngineException invalid) {
            throw failure(MALFORMED_YAML, SOURCE);
        } catch (IOException | SecurityException unavailable) {
            throw failure(FILE_UNAVAILABLE, SOURCE);
        } catch (RuntimeException defect) {
            throw failure(INTERNAL_FAULT, SOURCE);
        }
    }

    static Failure failure(Diagnostic.Reason reason, DiagnosticContext where) {
        var diagnostic = new Diagnostic(reason, where);
        return new Failure(
                new ExecutionResult(diagnostic.category().outcome(), List.of(diagnostic)), null);
    }

    private static java.io.InputStream openResolved(Path path) throws IOException {
        try (var root = Files.newDirectoryStream(path.getRoot())) {
            if (root instanceof SecureDirectoryStream<Path> secure)
                return openRelative(secure, path, 0);
            return Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS);
        }
    }

    private static java.io.InputStream openRelative(
            SecureDirectoryStream<Path> parent, Path path, int index) throws IOException {
        Path name = path.getName(index);
        if (index + 1 == path.getNameCount())
            return java.nio.channels.Channels.newInputStream(
                    parent.newByteChannel(
                            name,
                            java.util.Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)));
        try (var child = parent.newDirectoryStream(name, LinkOption.NOFOLLOW_LINKS)) {
            return openRelative(child, path, index + 1);
        }
    }
}
