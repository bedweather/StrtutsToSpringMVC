package com.converter.generator;

import com.converter.model.ActionMappingDef;

import java.util.List;

/**
 * Generates one Spring @RestController source file per Struts resource
 * (all &lt;action&gt; mappings sharing the same first path segment, e.g.
 * "/user/*"). Each original ActionMapping becomes one @RequestMapping-style
 * method (@GetMapping/@PostMapping/etc.), per TASK.md item 1 and item 3
 * (springdoc annotations on every generated controller).
 */
public class ControllerGenerator {

    public String generate(String packageName, String moduleName, String resourceName,
                            String resourceTypeName, List<ActionMappingDef> mappings) {
        String className = NameUtil.capitalize(resourceName) + "Controller";
        String basePath = "/api/" + moduleName + "/" + NameUtil.pluralize(resourceName);

        StringBuilder sb = new StringBuilder();
        sb.append("package ").append(packageName).append(".controller;\n\n");
        sb.append("import ").append(packageName).append(".dto.").append(resourceTypeName).append("Request;\n");
        sb.append("import ").append(packageName).append(".dto.").append(resourceTypeName).append("Response;\n");
        sb.append("import io.swagger.v3.oas.annotations.Operation;\n");
        sb.append("import io.swagger.v3.oas.annotations.tags.Tag;\n");
        sb.append("import jakarta.validation.Valid;\n");
        sb.append("import org.springframework.http.ResponseEntity;\n");
        sb.append("import org.springframework.web.bind.annotation.*;\n\n");
        sb.append("import java.util.List;\n\n");
        sb.append("/**\n");
        sb.append(" * Migrated from Struts module \"").append(moduleName)
                .append("\", action path prefix \"/").append(resourceName).append("/*\".\n");
        sb.append(" * See docs/migration-map.md for the full old-path -> new-path table.\n");
        sb.append(" */\n");
        sb.append("@RestController\n");
        sb.append("@RequestMapping(\"").append(basePath).append("\")\n");
        sb.append("@Tag(name = \"").append(NameUtil.capitalize(resourceName)).append("\")\n");
        sb.append("public class ").append(className).append(" {\n\n");

        for (ActionMappingDef mapping : mappings) {
            appendMethod(sb, mapping, resourceTypeName);
        }

        sb.append("}\n");
        return sb.toString();
    }

    private void appendMethod(StringBuilder sb, ActionMappingDef mapping, String resourceTypeName) {
        String actionName = mapping.getActionName();
        HttpMapping http = HttpMapping.forActionName(actionName);
        String methodName = actionName;

        sb.append("    // Migrated from Struts action path: ").append(mapping.getPath()).append("\n");
        sb.append("    @Operation(summary = \"").append(actionName).append(" ").append(resourceTypeName.toLowerCase())
                .append("\", description = \"Migrated from Struts action ").append(mapping.getPath()).append("\")\n");
        sb.append("    @").append(http.httpMethod).append("(\"").append(http.pathSuffix).append("\")\n");
        sb.append("    public ResponseEntity<");
        if (http.returnsCollection) {
            sb.append("List<").append(resourceTypeName).append("Response>");
        } else if ("delete".equals(actionName)) {
            sb.append("Void");
        } else {
            sb.append(resourceTypeName).append("Response");
        }
        sb.append("> ").append(methodName).append("(");

        boolean first = true;
        if (http.hasIdParam) {
            sb.append("@PathVariable Long id");
            first = false;
        }
        if (http.consumesBody) {
            if (!first) {
                sb.append(", ");
            }
            sb.append("@Valid @RequestBody ").append(resourceTypeName).append("Request request");
        }
        sb.append(") {\n");
        sb.append("        // TODO: delegate to the migrated service/DAO layer.\n");
        sb.append("        throw new UnsupportedOperationException(\"not yet implemented\");\n");
        sb.append("    }\n\n");
    }
}
