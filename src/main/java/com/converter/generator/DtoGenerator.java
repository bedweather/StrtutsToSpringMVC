package com.converter.generator;

import com.converter.model.FieldDef;

import java.util.List;

/**
 * Generates the input (Request) and output (Response) DTO source text for a
 * single Struts ActionForm, per TASK.md item 2: "将 ActionForm 转换为
 * OpenAPI，需要区分输入和输出的Dto+swagger的格式，validation.xml 规则转换为
 * Bean Validation 注解".
 *
 * Request DTO carries Bean Validation constraints derived from
 * validation.xml; Response DTO carries only @Schema documentation, since
 * outbound data is not validated.
 */
public class DtoGenerator {

    public String generateRequestDto(String packageName, String resourceName, List<FieldDef> fields) {
        StringBuilder sb = new StringBuilder();
        String className = resourceName + "Request";
        sb.append("package ").append(packageName).append(".dto;\n\n");
        sb.append("import io.swagger.v3.oas.annotations.media.Schema;\n");
        sb.append("import jakarta.validation.constraints.*;\n\n");
        sb.append("/**\n");
        sb.append(" * Input DTO for ").append(resourceName)
                .append(" create/update requests. Generated from the Struts ActionForm\n");
        sb.append(" * field declarations plus WEB-INF/validation.xml rules.\n");
        sb.append(" */\n");
        sb.append("@Schema(name = \"").append(className).append("\", description = \"")
                .append(resourceName).append(" create/update request\")\n");
        sb.append("public class ").append(className).append(" {\n\n");

        for (FieldDef field : fields) {
            appendRequestField(sb, field);
        }

        sb.append(generateAccessors(className, fields));
        sb.append("}\n");
        return sb.toString();
    }

    public String generateResponseDto(String packageName, String resourceName, List<FieldDef> fields) {
        StringBuilder sb = new StringBuilder();
        String className = resourceName + "Response";
        sb.append("package ").append(packageName).append(".dto;\n\n");
        sb.append("import io.swagger.v3.oas.annotations.media.Schema;\n\n");
        sb.append("/**\n");
        sb.append(" * Output DTO for ").append(resourceName).append(" responses.\n");
        sb.append(" */\n");
        sb.append("@Schema(name = \"").append(className).append("\", description = \"")
                .append(resourceName).append(" response\")\n");
        sb.append("public class ").append(className).append(" {\n\n");

        for (FieldDef field : fields) {
            sb.append("    @Schema(description = \"").append(field.getName()).append("\")\n");
            sb.append("    private ").append(field.getJavaType()).append(" ").append(field.getName()).append(";\n\n");
        }

        sb.append(generateAccessors(className, fields));
        sb.append("}\n");
        return sb.toString();
    }

    private void appendRequestField(StringBuilder sb, FieldDef field) {
        String schemaDesc = "description = \"" + field.getName() + "\""
                + (field.isRequired() ? ", requiredMode = Schema.RequiredMode.REQUIRED" : "");
        sb.append("    @Schema(").append(schemaDesc).append(")\n");

        if (field.isRequired()) {
            if ("String".equals(field.getJavaType())) {
                sb.append("    @NotBlank\n");
            } else {
                sb.append("    @NotNull\n");
            }
        }
        if (field.isEmail()) {
            sb.append("    @Email\n");
        }
        if (field.getMaxLength() != null || field.getMinLength() != null) {
            int min = field.getMinLength() != null ? field.getMinLength() : 0;
            sb.append("    @Size(");
            if (field.getMinLength() != null) {
                sb.append("min = ").append(min);
            }
            if (field.getMaxLength() != null) {
                if (field.getMinLength() != null) {
                    sb.append(", ");
                }
                sb.append("max = ").append(field.getMaxLength());
            }
            sb.append(")\n");
        }
        if (field.getPattern() != null) {
            sb.append("    @Pattern(regexp = \"").append(field.getPattern()).append("\")\n");
        }
        if (field.getMin() != null) {
            sb.append("    @Min(").append(field.getMin()).append(")\n");
        }
        if (field.getMax() != null) {
            sb.append("    @Max(").append(field.getMax()).append(")\n");
        }
        sb.append("    private ").append(field.getJavaType()).append(" ").append(field.getName()).append(";\n\n");
    }

    private String generateAccessors(String className, List<FieldDef> fields) {
        StringBuilder sb = new StringBuilder();
        for (FieldDef field : fields) {
            String cap = NameUtil.capitalize(field.getName());
            sb.append("    public ").append(field.getJavaType()).append(" get").append(cap).append("() {\n");
            sb.append("        return ").append(field.getName()).append(";\n");
            sb.append("    }\n\n");
            sb.append("    public void set").append(cap).append("(").append(field.getJavaType())
                    .append(" ").append(field.getName()).append(") {\n");
            sb.append("        this.").append(field.getName()).append(" = ").append(field.getName()).append(";\n");
            sb.append("    }\n\n");
        }
        return sb.toString();
    }
}
