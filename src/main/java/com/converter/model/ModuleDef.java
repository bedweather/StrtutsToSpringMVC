package com.converter.model;

import java.util.ArrayList;
import java.util.List;

/** A parsed Struts module (one struts-config*.xml file, e.g. the "us" module). */
public class ModuleDef {

    private String name;
    private final List<FormBeanDef> formBeans = new ArrayList<>();
    private final List<ActionMappingDef> actions = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<FormBeanDef> getFormBeans() {
        return formBeans;
    }

    public List<ActionMappingDef> getActions() {
        return actions;
    }

    public FormBeanDef findFormBean(String name) {
        return formBeans.stream()
                .filter(f -> f.getName().equals(name))
                .findFirst()
                .orElse(null);
    }
}
