package com.converter.generator;

/**
 * Heuristic mapping from a Struts action name (last path segment, e.g.
 * "list", "view", "create", "update", "delete") to an HTTP method + REST
 * sub-path template on the generated Spring controller.
 *
 * Struts 1.x action mappings carry no HTTP verb of their own (everything is
 * effectively GET/POST via *.do); TASK.md does not specify a naming
 * convention, so this heuristic is a documented decision (see
 * docs/DECISIONS.md) rather than something derived from the source config.
 */
public final class HttpMapping {

    public final String httpMethod;
    /** Path template appended after the resource base path, e.g. "" or "/{id}". */
    public final String pathSuffix;
    public final boolean hasIdParam;
    public final boolean returnsCollection;
    public final boolean consumesBody;

    private HttpMapping(String httpMethod, String pathSuffix, boolean hasIdParam,
                         boolean returnsCollection, boolean consumesBody) {
        this.httpMethod = httpMethod;
        this.pathSuffix = pathSuffix;
        this.hasIdParam = hasIdParam;
        this.returnsCollection = returnsCollection;
        this.consumesBody = consumesBody;
    }

    public static HttpMapping forActionName(String actionName) {
        switch (actionName) {
            case "list":
                return new HttpMapping("GetMapping", "", false, true, false);
            case "view":
                return new HttpMapping("GetMapping", "/{id}", true, false, false);
            case "create":
                return new HttpMapping("PostMapping", "", false, false, true);
            case "update":
                return new HttpMapping("PutMapping", "/{id}", true, false, true);
            case "delete":
                return new HttpMapping("DeleteMapping", "/{id}", true, false, false);
            default:
                // Unrecognized action name: fall back to a POST sub-resource,
                // keeping the original Struts action name in the path so
                // nothing is silently dropped.
                return new HttpMapping("PostMapping", "/" + actionName, false, false, true);
        }
    }
}
