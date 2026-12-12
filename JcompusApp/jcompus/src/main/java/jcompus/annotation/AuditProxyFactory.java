package jcompus.annotation;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.Arrays;

public final class AuditProxyFactory {

    private AuditProxyFactory() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T createProxy(T target, Class<T> interfaceType) {
        return (T) Proxy.newProxyInstance(
                interfaceType.getClassLoader(),
                new Class<?>[]{interfaceType},
                new AuditInvocationHandler(target)
        );
    }

    private record AuditInvocationHandler(Object target) implements InvocationHandler {
        @Override
        public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
            Auditable auditable = method.getAnnotation(Auditable.class);
            if (auditable == null) {
                Method targetMethod = target.getClass().getMethod(method.getName(), method.getParameterTypes());
                auditable = targetMethod.getAnnotation(Auditable.class);
            }

            if (auditable != null) {
                System.out.printf("[AUDIT %s] Action='%s' | Méthode=%s | Args=%s%n",
                        LocalDateTime.now(),
                        auditable.action(),
                        method.getName(),
                        Arrays.toString(args));
            }

            //return method.invoke(target, args); // remplacement dun simple retour par une gestion derreurs
            try { return method.invoke(target, args); } catch (InvocationTargetException e) { throw e.getCause(); }
        }
    }
}