package com.converter.model;

import java.util.ArrayList;
import java.util.List;

/** A single Struts <action> mapping (one ActionMapping, no DispatchAction support). */
public class ActionMappingDef {

    private String path;
    private String type;
    private String formName;
    private String scope;
    private String input;
    private boolean validate;
    private final List<ForwardDef> forwards = new ArrayList<>();

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getFormName() {
        return formName;
    }

    public void setFormName(String formName) {
        this.formName = formName;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public String getInput() {
        return input;
    }

    public void setInput(String input) {
        this.input = input;
    }

    public boolean isValidate() {
        return validate;
    }

    public void setValidate(boolean validate) {
        this.validate = validate;
    }

    public List<ForwardDef> getForwards() {
        return forwards;
    }

    /** Last non-empty path segment, e.g. "/user/list" -&gt; "list". */
    public String getActionName() {
        String p = path.startsWith("/") ? path.substring(1) : path;
        String[] parts = p.split("/");
        return parts[parts.length - 1];
    }

    /** First path segment, used to group mappings into one resource controller, e.g. "/user/list" -&gt; "user". */
    public String getResourceName() {
        String p = path.startsWith("/") ? path.substring(1) : path;
        String[] parts = p.split("/");
        return parts[0];
    }
}
