package com.converter.model;

/** A single Struts <forward> entry inside an <action> mapping. */
public class ForwardDef {

    private final String name;
    private final String path;
    private final boolean redirect;

    public ForwardDef(String name, String path, boolean redirect) {
        this.name = name;
        this.path = path;
        this.redirect = redirect;
    }

    public String getName() {
        return name;
    }

    public String getPath() {
        return path;
    }

    public boolean isRedirect() {
        return redirect;
    }
}
