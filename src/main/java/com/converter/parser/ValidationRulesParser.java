package com.converter.parser;

import com.converter.model.FieldDef;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Parses Commons Validator rules (WEB-INF/validation.xml) for a single
 * &lt;form name="..."&gt; entry into constraint data, keyed by field name.
 * Supported "depends" tokens: required, email, maxlength, minlength, mask,
 * integer, intRange. Anything else is ignored (see docs/DECISIONS.md).
 */
public class ValidationRulesParser {

    /** Returns constraints for the given form name, keyed by field property name. */
    public Map<String, FieldConstraints> parse(File validationXml, String formName) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(false);
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> new org.xml.sax.InputSource(new java.io.StringReader("")));
        Document doc = builder.parse(validationXml);
        doc.getDocumentElement().normalize();

        Map<String, FieldConstraints> result = new LinkedHashMap<>();
        NodeList formNodes = doc.getElementsByTagName("form");
        for (int i = 0; i < formNodes.getLength(); i++) {
            Element formEl = (Element) formNodes.item(i);
            if (!formName.equals(formEl.getAttribute("name"))) {
                continue;
            }
            NodeList fieldNodes = formEl.getElementsByTagName("field");
            for (int f = 0; f < fieldNodes.getLength(); f++) {
                Element fieldEl = (Element) fieldNodes.item(f);
                String property = fieldEl.getAttribute("property");
                String depends = fieldEl.getAttribute("depends");
                FieldConstraints constraints = new FieldConstraints();
                constraints.depends = depends == null ? "" : depends;
                constraints.vars = readVars(fieldEl);
                result.put(property, constraints);
            }
        }
        return result;
    }

    private Map<String, String> readVars(Element fieldEl) {
        Map<String, String> vars = new LinkedHashMap<>();
        NodeList varNodes = fieldEl.getElementsByTagName("var");
        for (int i = 0; i < varNodes.getLength(); i++) {
            Element varEl = (Element) varNodes.item(i);
            String name = textOfChild(varEl, "var-name");
            String value = textOfChild(varEl, "var-value");
            if (name != null) {
                vars.put(name, value);
            }
        }
        return vars;
    }

    private String textOfChild(Element parent, String childTag) {
        NodeList nodes = parent.getElementsByTagName(childTag);
        if (nodes.getLength() == 0) {
            return null;
        }
        Node node = nodes.item(0);
        return node.getTextContent() == null ? null : node.getTextContent().trim();
    }

    /** Applies parsed constraints onto a {@link FieldDef} instance in place. */
    public void applyTo(FieldDef field, FieldConstraints constraints) {
        if (constraints == null) {
            return;
        }
        String depends = constraints.depends;
        if (depends.contains("required")) {
            field.setRequired(true);
        }
        if (depends.contains("email")) {
            field.setEmail(true);
        }
        if (depends.contains("integer")) {
            field.setIntegerOnly(true);
        }
        if (depends.contains("maxlength") && constraints.vars.containsKey("maxlength")) {
            field.setMaxLength(Integer.valueOf(constraints.vars.get("maxlength")));
        }
        if (depends.contains("minlength") && constraints.vars.containsKey("minlength")) {
            field.setMinLength(Integer.valueOf(constraints.vars.get("minlength")));
        }
        if (depends.contains("mask") && constraints.vars.containsKey("mask")) {
            field.setPattern(constraints.vars.get("mask"));
        }
        if (depends.contains("intRange")) {
            if (constraints.vars.containsKey("min")) {
                field.setMin(Integer.valueOf(constraints.vars.get("min")));
            }
            if (constraints.vars.containsKey("max")) {
                field.setMax(Integer.valueOf(constraints.vars.get("max")));
            }
        }
    }

    /** Raw depends/var data for one form field, before being merged into a FieldDef. */
    public static class FieldConstraints {
        public String depends = "";
        public Map<String, String> vars = new LinkedHashMap<>();
    }
}
