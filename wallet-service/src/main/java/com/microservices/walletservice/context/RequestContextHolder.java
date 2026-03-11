package com.microservices.walletservice.context;

public class RequestContextHolder {
    private static final ThreadLocal<RequestContext> CONTEXT = new ThreadLocal<>();
    public static void set(RequestContext context) { CONTEXT.set(context); }
    public static RequestContext get() { return CONTEXT.get(); }
    public static void clear() { CONTEXT.remove(); }
}
