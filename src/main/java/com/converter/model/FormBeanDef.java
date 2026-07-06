package com.converter.model;

/** A single Struts <form-bean> entry, e.g. name="userForm" type="com.legacy.us.form.UserForm". */
public class FormBeanDef {

    private final String name;
    private final String type;

    public FormBeanDef(String name, String type) {
        this.name = name;
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    /** Simple class name, e.g. "UserForm" from "com.legacy.us.form.UserForm". */
    public String getSimpleTypeName() {
        int idx = type.lastIndexOf('.');
        return idx >= 0 ? type.substring(idx + 1) : type;
    }
}
