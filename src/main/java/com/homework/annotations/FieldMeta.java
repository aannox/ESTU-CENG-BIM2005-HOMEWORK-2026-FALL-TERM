package com.homework.annotations;

import java.lang.annotation.Annotation;
import java.util.List;
import java.util.function.Function;

public record FieldMeta(String name,
                        List<Annotation> annotations,
                        Function<Object, Object> reader) {
    Object read(Object target) {
        return reader.apply(target);
    }
}