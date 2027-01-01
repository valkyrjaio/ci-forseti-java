/*
 * This file is part of the Valkyrja Forseti package.
 *
 * Copyright (c) 2016-present Melech Mizrachi
 *
 * Released under the MIT License. See LICENSE.md for details.
 */

package io.valkyrja.forseti.support;

import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import io.valkyrja.forseti.throwable.exception.VectorDefectException;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;
import org.jspecify.annotations.Nullable;

public final class JavaSource {

    private JavaSource() {}

    /** Get each literal string that is the first argument of a call to one of the methods. */
    public static List<String> readArguments(Path file, Set<String> methods) {
        return readArguments(file, methods, ToolProvider.getSystemJavaCompiler());
    }

    /**
     * Get each literal string that is the first argument of a call to one of the methods.
     *
     * @param compiler The compiler that parses the file, or null when the Java runtime has none
     */
    public static List<String> readArguments(
            Path file, Set<String> methods, @Nullable JavaCompiler compiler) {
        if (compiler == null) {
            throw new VectorDefectException(
                    "Cannot read `" + file + "`: the Java runtime has no compiler, so use a JDK");
        }

        try {
            JavacTask task =
                    (JavacTask)
                            compiler.getTask(
                                    null,
                                    null,
                                    new DiagnosticCollector<>(),
                                    List.of("-proc:none"),
                                    null,
                                    List.of(new Source(Files.readString(file))));
            ArgumentScanner scanner = new ArgumentScanner(methods);

            scanner.scan(task.parse(), null);

            return List.copyOf(scanner.arguments);
        } catch (IOException exception) {
            throw new VectorDefectException(
                    "Cannot read `" + file + "`: it is not a readable file", exception);
        }
    }

    private static final class Source extends SimpleJavaFileObject {

        private final String content;

        private Source(String content) {
            super(URI.create("string:///Source.java"), JavaFileObject.Kind.SOURCE);
            this.content = content;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return content;
        }
    }

    private static final class ArgumentScanner extends TreeScanner<@Nullable Void, @Nullable Void> {

        private final List<String> arguments = new ArrayList<>();

        private final Set<String> methods;

        private ArgumentScanner(Set<String> methods) {
            this.methods = methods;
        }

        @Override
        public @Nullable Void visitMethodInvocation(
                MethodInvocationTree call, @Nullable Void parameter) {
            if (methods.contains(getName(call.getMethodSelect()))
                    && !call.getArguments().isEmpty()
                    && call.getArguments().get(0) instanceof LiteralTree literal
                    && literal.getValue() instanceof String argument) {
                arguments.add(argument);
            }

            return super.visitMethodInvocation(call, parameter);
        }

        private static String getName(ExpressionTree method) {
            if (method instanceof MemberSelectTree member) {
                return member.getIdentifier().toString();
            }

            // The parser also accepts `a.@B c()`, which the compiler rejects later.
            return method instanceof IdentifierTree identifier
                    ? identifier.getName().toString()
                    : "";
        }
    }
}
