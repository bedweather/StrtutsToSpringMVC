package com.converter.model;

/**
 * A form field merged from two sources:
 *  - the ActionForm .java field declaration (name + Java type)
 *  - the matching Commons Validator &lt;field&gt; rule in validation.xml (constraints)
 * This is what DtoGenerator turns into a Bean Validation annotated DTO field.
 */
public class FieldDef {

    private final String name;
    private final String javaType;

    private boolean required;
    private boolean email;
    private Integer maxLength;
    private Integer minLength;
    private String pattern;
    private Integer min;
    private Integer max;
    private boolean integerOnly;

    public FieldDef(String name, String javaType) {
        this.name = name;
        this.javaType = javaType;
    }

    public String getName() {
        return name;
    }

    public String getJavaType() {
        return javaType;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public boolean isEmail() {
        return email;
    }

    public void setEmail(boolean email) {
        this.email = email;
    }

    public Integer getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(Integer maxLength) {
        this.maxLength = maxLength;
    }

    public Integer getMinLength() {
        return minLength;
    }

    public void setMinLength(Integer minLength) {
        this.minLength = minLength;
    }

    public String getPattern() {
        return pattern;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    public Integer getMin() {
        return min;
    }

    public void setMin(Integer min) {
        this.min = min;
    }

    public Integer getMax() {
        return max;
    }

    public void setMax(Integer max) {
        this.max = max;
    }

    public boolean isIntegerOnly() {
        return integerOnly;
    }

    public void setIntegerOnly(boolean integerOnly) {
        this.integerOnly = integerOnly;
    }

    /** True if this field carries any Bean Validation constraint at all. */
    public boolean hasAnyConstraint() {
        return required || email || maxLength != null || minLength != null
                || pattern != null || min != null || max != null;
    }
}
