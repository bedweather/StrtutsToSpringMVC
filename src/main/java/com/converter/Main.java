package com.converter;

import com.converter.generator.ControllerGenerator;
import com.converter.generator.DtoGenerator;
import com.converter.generator.MigrationMapGenerator;
import com.converter.generator.NameUtil;
import com.converter.generator.OpenApiGenerator;
import com.converter.model.ActionMappingDef;
import com.converter.model.FieldDef;
import com.converter.model.FormBeanDef;
import com.converter.model.ModuleDef;
import com.converter.parser.ActionFormSourceParser;
import com.converter.parser.StrutsConfigParser;
import com.converter.parser.ValidationRulesParser;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CLI entry point for the Struts1.3 -&gt; Spring MVC6 / OpenAPI converter.
 *
 * Usage:
 *   module component-wide conversion (whole Struts module):
 *     java -jar converter.jar module &lt;moduleName&gt; &lt;struts-config-module.xml&gt; \
 *          &lt;validation.xml|NONE&gt; &lt;formSourceDir&gt; &lt;outputDir&gt; &lt;newPackage&gt;
 *
 *   single-component conversion, ActionForm only (-&gt; DTOs):
 *     java -jar converter.jar form &lt;ActionForm.java&gt; &lt;validation.xml|NONE&gt; \
 *          &lt;formName&gt; &lt;resourceTypeName&gt; &lt;outputDir&gt; &lt;newPackage&gt;
 *
 *   single-component conversion, one Action mapping only (-&gt; Controller):
 *     java -jar converter.jar action &lt;moduleName&gt; &lt;struts-config-module.xml&gt; \
 *          &lt;actionPath&gt; &lt;resourceTypeName&gt; &lt;outputDir&gt; &lt;newPackage&gt;
 */
public class Main {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsageAndExit();
        }

        switch (args[0]) {
            case "module" -> runModule(args);
            case "form" -> runForm(args);
            case "action" -> runAction(args);
            default -> printUsageAndExit();
        }
    }

    private static void runModule(String[] args) throws Exception {
        if (args.length < 7) {
            printUsageAndExit();
        }
        String moduleName = args[1];
        File strutsConfigXml = new File(args[2]);
        String validationXmlArg = args[3];
        Path formSourceDir = Paths.get(args[4]);
        Path outputDir = Paths.get(args[5]);
        String newPackage = args[6];

        ModuleDef module = new StrutsConfigParser().parse(strutsConfigXml, moduleName);
        System.out.println("[converter] Parsed module \"" + moduleName + "\": "
                + module.getFormBeans().size() + " form-bean(s), "
                + module.getActions().size() + " action mapping(s).");

        File validationXml = "NONE".equals(validationXmlArg) ? null : new File(validationXmlArg);

        // Group actions by resource (first path segment), e.g. all "/user/*" together.
        Map<String, List<ActionMappingDef>> byResource = new LinkedHashMap<>();
        for (ActionMappingDef mapping : module.getActions()) {
            byResource.computeIfAbsent(mapping.getResourceName(), k -> new ArrayList<>()).add(mapping);
        }

        MigrationMapGenerator migrationMapGenerator = new MigrationMapGenerator();
        Files.createDirectories(outputDir.resolve("docs"));
        Files.writeString(outputDir.resolve("docs").resolve("migration-map.md"),
                migrationMapGenerator.generate(module, newPackage));
        System.out.println("[converter] Wrote docs/migration-map.md");

        for (Map.Entry<String, List<ActionMappingDef>> entry : byResource.entrySet()) {
            String resourceName = entry.getKey();
            List<ActionMappingDef> mappings = entry.getValue();

            // Resolve which form-bean (if any) backs this resource's mutating actions.
            String formName = mappings.stream()
                    .map(ActionMappingDef::getFormName)
                    .filter(n -> n != null)
                    .findFirst()
                    .orElse(null);

            String resourceTypeName = NameUtil.capitalize(resourceName);
            List<FieldDef> fields;
            if (formName != null) {
                FormBeanDef formBean = module.findFormBean(formName);
                Path formJavaFile = formSourceDir.resolve(formBean.getSimpleTypeName() + ".java");
                fields = loadFields(formJavaFile, validationXml, formName);
            } else {
                fields = List.of();
            }

            generateResource(newPackage, moduleName, resourceName, resourceTypeName, mappings, fields, outputDir);
        }

        System.out.println("[converter] Done. Output written under " + outputDir.toAbsolutePath());
    }

    private static void runForm(String[] args) throws Exception {
        if (args.length < 7) {
            printUsageAndExit();
        }
        Path formJavaFile = Paths.get(args[1]);
        String validationXmlArg = args[2];
        String formName = args[3];
        String resourceTypeName = args[4];
        Path outputDir = Paths.get(args[5]);
        String newPackage = args[6];

        File validationXml = "NONE".equals(validationXmlArg) ? null : new File(validationXmlArg);
        List<FieldDef> fields = loadFields(formJavaFile, validationXml, formName);

        DtoGenerator dtoGenerator = new DtoGenerator();
        Path dtoDir = outputDir.resolve(newPackage.replace('.', '/')).resolve("dto");
        Files.createDirectories(dtoDir);
        Files.writeString(dtoDir.resolve(resourceTypeName + "Request.java"),
                dtoGenerator.generateRequestDto(newPackage, resourceTypeName, fields));
        Files.writeString(dtoDir.resolve(resourceTypeName + "Response.java"),
                dtoGenerator.generateResponseDto(newPackage, resourceTypeName, fields));

        System.out.println("[converter] Generated " + resourceTypeName + "Request.java / "
                + resourceTypeName + "Response.java under " + dtoDir.toAbsolutePath());
    }

    private static void runAction(String[] args) throws Exception {
        if (args.length < 7) {
            printUsageAndExit();
        }
        String moduleName = args[1];
        File strutsConfigXml = new File(args[2]);
        String actionPath = args[3];
        String resourceTypeName = args[4];
        Path outputDir = Paths.get(args[5]);
        String newPackage = args[6];

        ModuleDef module = new StrutsConfigParser().parse(strutsConfigXml, moduleName);
        ActionMappingDef mapping = module.getActions().stream()
                .filter(a -> a.getPath().equals(actionPath))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No <action path=\"" + actionPath + "\"> found"));

        ControllerGenerator controllerGenerator = new ControllerGenerator();
        String source = controllerGenerator.generate(newPackage, moduleName, mapping.getResourceName(),
                resourceTypeName, List.of(mapping));

        Path controllerDir = outputDir.resolve(newPackage.replace('.', '/')).resolve("controller");
        Files.createDirectories(controllerDir);
        String className = NameUtil.capitalize(mapping.getResourceName()) + "Controller";
        Files.writeString(controllerDir.resolve(className + ".java"), source);

        System.out.println("[converter] Generated " + className + ".java (single action \""
                + actionPath + "\") under " + controllerDir.toAbsolutePath());
    }

    private static List<FieldDef> loadFields(Path formJavaFile, File validationXml, String formName) throws Exception {
        List<FieldDef> fields = new ActionFormSourceParser().parseFields(formJavaFile);
        if (validationXml != null) {
            ValidationRulesParser validationParser = new ValidationRulesParser();
            Map<String, ValidationRulesParser.FieldConstraints> constraints =
                    validationParser.parse(validationXml, formName);
            for (FieldDef field : fields) {
                validationParser.applyTo(field, constraints.get(field.getName()));
            }
        }
        return fields;
    }

    private static void generateResource(String newPackage, String moduleName, String resourceName,
                                          String resourceTypeName, List<ActionMappingDef> mappings,
                                          List<FieldDef> fields, Path outputDir) throws Exception {
        Path base = outputDir.resolve(newPackage.replace('.', '/'));
        Path controllerDir = base.resolve("controller");
        Path dtoDir = base.resolve("dto");
        Files.createDirectories(controllerDir);
        Files.createDirectories(dtoDir);

        ControllerGenerator controllerGenerator = new ControllerGenerator();
        String controllerSource = controllerGenerator.generate(newPackage, moduleName, resourceName, resourceTypeName, mappings);
        String className = NameUtil.capitalize(resourceName) + "Controller";
        Files.writeString(controllerDir.resolve(className + ".java"), controllerSource);
        System.out.println("[converter] Generated controller/" + className + ".java");

        if (!fields.isEmpty()) {
            DtoGenerator dtoGenerator = new DtoGenerator();
            Files.writeString(dtoDir.resolve(resourceTypeName + "Request.java"),
                    dtoGenerator.generateRequestDto(newPackage, resourceTypeName, fields));
            Files.writeString(dtoDir.resolve(resourceTypeName + "Response.java"),
                    dtoGenerator.generateResponseDto(newPackage, resourceTypeName, fields));
            System.out.println("[converter] Generated dto/" + resourceTypeName + "Request.java, "
                    + resourceTypeName + "Response.java");

            OpenApiGenerator openApiGenerator = new OpenApiGenerator();
            String yaml = openApiGenerator.generate(moduleName, resourceName, resourceTypeName, mappings, fields);
            Files.writeString(outputDir.resolve("openapi-" + resourceName + ".yaml"), yaml);
            System.out.println("[converter] Generated openapi-" + resourceName + ".yaml");
        }
    }

    private static void printUsageAndExit() {
        System.err.println("Usage:");
        System.err.println("  module <moduleName> <struts-config-module.xml> <validation.xml|NONE> <formSourceDir> <outputDir> <newPackage>");
        System.err.println("  form <ActionForm.java> <validation.xml|NONE> <formName> <resourceTypeName> <outputDir> <newPackage>");
        System.err.println("  action <moduleName> <struts-config-module.xml> <actionPath> <resourceTypeName> <outputDir> <newPackage>");
        System.exit(1);
    }
}
