package com.homework.annotations;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnnotationEvaluator {
    private final Map<Class<? extends Annotation>, AnnotationHandler<?>> handlers = new HashMap<>();

    public <A extends Annotation> void register(AnnotationHandler<A> h) {
        handlers.put(h.annotationType(), h);
    }

    public List<String> evaluate(Object target) {
        List<String> errors = new ArrayList<>();

        for (var a: target.getClass().getAnnotations()) {
            var handler = handlers.get(a.annotationType());
            if (handler != null) {
                invoke(handler, a, target, target, target.getClass().getSimpleName(), errors);
            }
        }

        for (var meta: scan(target.getClass())) {
            var value = meta.read(target);
            for (var a: meta.annotations()) {
                var handler = handlers.get(a.annotationType());
                if (handler != null) {
                    invoke(handler, a, value, target, meta.name(), errors);
                }
            }
        }

        return errors;
    }

    private List<FieldMeta> scan(Class<?> type) {
        List<FieldMeta> metas = new ArrayList<>();
        if (type.isRecord()) {
            for (RecordComponent c: type.getRecordComponents()) {
                Method accessor = c.getAccessor();
                accessor.setAccessible(true);
                metas.add(new FieldMeta(c.getName(), List.of(c.getAnnotations()), obj -> {
                    try {
                        return accessor.invoke(obj);
                    }
                    catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }));
            }
        } else {
            for (Field f: type.getDeclaredFields()) {
                f.setAccessible(true);
                metas.add(new FieldMeta(f.getName(), List.of(f.getAnnotations()), obj -> {
                    try {
                        return f.get(obj);
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    }
                }));
            }
        }
        return List.copyOf(metas);
    }

    @SuppressWarnings("unchecked")
    private <T extends Annotation> void invoke(AnnotationHandler<T> handler,
                                          Annotation annotation,
                                          Object value,
                                          Object owner,
                                          String name,
                                          List<String> errors)  {
        try {
            handler.handle((T) annotation, value, owner, name, errors);
        } catch (IOException ignored) {}
    }

}
