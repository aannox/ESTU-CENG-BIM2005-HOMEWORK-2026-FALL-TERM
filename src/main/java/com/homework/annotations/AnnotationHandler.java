package com.homework.annotations;

import java.io.IOException;
import java.lang.annotation.Annotation;
import java.util.List;

public interface AnnotationHandler<T extends Annotation> {
    Class<T> annotationType();
    void handle(T annotation, Object value, Object owner, String name, List<String> errors) throws IOException;
}
