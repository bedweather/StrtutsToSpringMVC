package com.converter.generator;

import com.converter.model.ActionMappingDef;
import com.converter.model.FieldDef;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Emits a standalone openapi.yaml describing the generated controller's
 * endpoints and DTO schemas (TASK.md item 11(b)). Built by hand-writing YAML
 * text rather than pulling in a YAML library, to keep the converter tool
 * free of third-party dependencies (see docs/DECISIONS.md).
 */
public class OpenApiGenerator {

    public String generate(String moduleName, String resourceName, String resourceTypeName,
                            List<ActionMappingDef> mappings, List<FieldDef> fields) {
        String basePath = "/api/" + moduleName + "/" + NameUtil.pluralize(resourceName);
        StringBuilder sb = new StringBuilder();

        sb.append("openapi: 3.0.3\n");
        sb.append("info:\n");
        sb.append("  title: ").append(NameUtil.capitalize(resourceName)).append(" API (migrated from Struts module \"")
                .append(moduleName).append("\")\n");
        sb.append("  version: 1.0.0\n");
        sb.append("paths:\n");

        Map<String, StringBuilder> pathBlocks = new LinkedHashMap<>();

        for (ActionMappingDef mapping : mappings) {
            String actionName = mapping.getActionName();
            HttpMapping http = HttpMapping.forActionName(actionName);
            String fullPath = basePath + http.pathSuffix;
            String verb = http.httpMethod.replace("Mapping", "").toLowerCase();

            StringBuilder op = new StringBuilder();
            op.append("    ").append(verb).append(":\n");
            op.append("      summary: ").append(actionName).append(" ").append(resourceName).append("\n");
            op.append("      description: Migrated from Struts action ").append(mapping.getPath()).append("\n");
            op.append("      operationId: ").append(actionName).append(NameUtil.capitalize(resourceTypeName)).append("\n");
            if (http.hasIdParam) {
                op.append("      parameters:\n");
                op.append("        - name: id\n");
                op.append("          in: path\n");
                op.append("          required: true\n");
                op.append("          schema:\n");
                op.append("            type: integer\n");
                op.append("            format: int64\n");
            }
            if (http.consumesBody) {
                op.append("      requestBody:\n");
                op.append("        required: true\n");
                op.append("        content:\n");
                op.append("          application/json:\n");
                op.append("            schema:\n");
                op.append("              $ref: '#/components/schemas/").append(resourceTypeName).append("Request'\n");
            }
            op.append("      responses:\n");
            if ("delete".equals(actionName)) {
                op.append("        '204':\n          description: Deleted\n");
                op.append("        '404':\n          description: Not found\n");
            } else if ("create".equals(actionName)) {
                op.append("        '201':\n");
                op.append("          description: Created\n");
                op.append("          content:\n            application/json:\n              schema:\n                $ref: '#/components/schemas/")
                        .append(resourceTypeName).append("Response'\n");
            } else {
                op.append("        '200':\n");
                op.append("          description: OK\n");
                op.append("          content:\n            application/json:\n              schema:\n");
                if (http.returnsCollection) {
                    op.append("                type: array\n");
                    op.append("                items:\n                  $ref: '#/components/schemas/")
                            .append(resourceTypeName).append("Response'\n");
                } else {
                    op.append("                $ref: '#/components/schemas/").append(resourceTypeName).append("Response'\n");
                }
                if (http.hasIdParam) {
                    op.append("        '404':\n          description: Not found\n");
                }
            }

            pathBlocks.computeIfAbsent(fullPath, k -> new StringBuilder()).append(op);
        }

        for (Map.Entry<String, StringBuilder> entry : pathBlocks.entrySet()) {
            sb.append("  ").append(entry.getKey()).append(":\n");
            sb.append(entry.getValue());
        }

        sb.append("components:\n");
        sb.append("  schemas:\n");
        appendSchema(sb, resourceTypeName + "Request", fields, true);
        appendSchema(sb, resourceTypeName + "Response", fields, false);

        return sb.toString();
    }

    private void appendSchema(StringBuilder sb, String schemaName, List<FieldDef> fields, boolean withConstraints) {
        sb.append("    ").append(schemaName).append(":\n");
        sb.append("      type: object\n");
        sb.append("      properties:\n");
        for (FieldDef field : fields) {
            sb.append("        ").append(field.getName()).append(":\n");
            sb.append("          type: ").append(openApiType(field.getJavaType())).append("\n");
            String format = openApiFormat(field.getJavaType());
            if (format != null) {
                sb.append("          format: ").append(format).append("\n");
            }
            if (withConstraints) {
                if (field.getMaxLength() != null) {
                    sb.append("          maxLength: ").append(field.getMaxLength()).append("\n");
                }
                if (field.getMinLength() != null) {
                    sb.append("          minLength: ").append(field.getMinLength()).append("\n");
                }
                if (field.getPattern() != null) {
                    sb.append("          pattern: \"").append(field.getPattern()).append("\"\n");
                }
                if (field.getMin() != null) {
                    sb.append("          minimum: ").append(field.getMin()).append("\n");
                }
                if (field.getMax() != null) {
                    sb.append("          maximum: ").append(field.getMax()).append("\n");
                }
            }
        }
        if (withConstraints) {
            List<String> required = fields.stream().filter(FieldDef::isRequired).map(FieldDef::getName).toList();
            if (!required.isEmpty()) {
                sb.append("      required:\n");
                for (String name : required) {
                    sb.append("        - ").append(name).append("\n");
                }
            }
        }
    }

    private String openApiType(String javaType) {
        return switch (javaType) {
            case "Long", "long", "Integer", "int" -> "integer";
            case "Double", "double", "Float", "float", "BigDecimal" -> "number";
            case "Boolean", "boolean" -> "boolean";
            default -> "string";
        };
    }

    private String openApiFormat(String javaType) {
        return switch (javaType) {
            case "Long", "long" -> "int64";
            case "Integer", "int" -> "int32";
            case "Double", "double" -> "double";
            case "Float", "float" -> "float";
            default -> null;
        };
    }
}
