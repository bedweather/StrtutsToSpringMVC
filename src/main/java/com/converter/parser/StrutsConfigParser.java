package com.converter.parser;

import com.converter.model.ActionMappingDef;
import com.converter.model.ForwardDef;
import com.converter.model.FormBeanDef;
import com.converter.model.ModuleDef;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;

/**
 * Parses a single Struts 1.3 module config file (struts-config.xml or
 * struts-config-&lt;module&gt;.xml) into a {@link ModuleDef}.
 *
 * DispatchAction-style "parameter=method" dispatching is intentionally not
 * supported (see TASK.md item 9 / docs/DECISIONS.md) - each &lt;action&gt;
 * is treated as a single, independent operation.
 */
public class StrutsConfigParser {

    public ModuleDef parse(File strutsConfigXml, String moduleName) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(false);
        factory.setNamespaceAware(false);
        // Struts config files reference an external DTD; disable network/file
        // fetch of that DTD so parsing works fully offline.
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) -> new org.xml.sax.InputSource(new java.io.StringReader("")));
        Document doc = builder.parse(strutsConfigXml);
        doc.getDocumentElement().normalize();

        ModuleDef module = new ModuleDef();
        module.setName(moduleName);

        NodeList formBeanNodes = doc.getElementsByTagName("form-bean");
        for (int i = 0; i < formBeanNodes.getLength(); i++) {
            Element el = (Element) formBeanNodes.item(i);
            module.getFormBeans().add(new FormBeanDef(el.getAttribute("name"), el.getAttribute("type")));
        }

        NodeList actionNodes = doc.getElementsByTagName("action");
        for (int i = 0; i < actionNodes.getLength(); i++) {
            Element el = (Element) actionNodes.item(i);
            ActionMappingDef mapping = new ActionMappingDef();
            mapping.setPath(el.getAttribute("path"));
            mapping.setType(el.getAttribute("type"));
            mapping.setFormName(emptyToNull(el.getAttribute("name")));
            mapping.setScope(emptyToNull(el.getAttribute("scope")));
            mapping.setInput(emptyToNull(el.getAttribute("input")));
            mapping.setValidate("true".equalsIgnoreCase(el.getAttribute("validate")));

            NodeList children = el.getChildNodes();
            for (int j = 0; j < children.getLength(); j++) {
                Node child = children.item(j);
                if (child.getNodeType() == Node.ELEMENT_NODE && "forward".equals(child.getNodeName())) {
                    Element fwd = (Element) child;
                    mapping.getForwards().add(new ForwardDef(
                            fwd.getAttribute("name"),
                            fwd.getAttribute("path"),
                            "true".equalsIgnoreCase(fwd.getAttribute("redirect"))));
                }
            }
            module.getActions().add(mapping);
        }

        return module;
    }

    private static String emptyToNull(String value) {
        return (value == null || value.isEmpty()) ? null : value;
    }
}
