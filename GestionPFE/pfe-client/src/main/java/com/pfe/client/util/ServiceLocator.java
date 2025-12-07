package com.pfe.client.util;
import com.pfe.common.service.IPfeService;
import javax.naming.*;
import java.util.Properties;
public class ServiceLocator {
    public static IPfeService getService() {
        try {
            Properties props = new Properties();
            props.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.rmi.registry.RegistryContextFactory");
            props.put(Context.PROVIDER_URL, "rmi://localhost:1099");
            Context ctx = new InitialContext(props);
            return (IPfeService) ctx.lookup("ServicePFE");
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}