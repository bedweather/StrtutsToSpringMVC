package com.converter.parser;

import com.converter.model.FieldDef;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight source-level reader for an ActionForm .java file (per TASK.md
 * item 8: "form-bean 字段来源... 能提供 ActionForm 的 .java 文件本身吗").
 * Only field declarations are needed, not full semantic parsing, so this
 * uses a targeted regex instead of pulling in a full Java parser dependency
 * (keeps the converter dependency-free - see docs/DECISIONS.md).
 */
public class ActionFormSourceParser {

    // Matches: private <Type> <name>;   (skips static/final constants)
    private static final Pattern FIELD_PATTERN =
            Pattern.compile("private\\s+(?!static)(?!final)([\\w.]+(?:<[^>]+>)?)\\s+(\\w+)\\s*;");

    public List<FieldDef> parseFields(Path actionFormJavaFile) throws Exception {
        String source = Files.readString(actionFormJavaFile);
        List<FieldDef> fields = new ArrayList<>();
        Matcher matcher = FIELD_PATTERN.matcher(source);
        while (matcher.find()) {
            String type = matcher.group(1);
            String name = matcher.group(2);
            fields.add(new FieldDef(name, type));
        }
        return fields;
    }
}
