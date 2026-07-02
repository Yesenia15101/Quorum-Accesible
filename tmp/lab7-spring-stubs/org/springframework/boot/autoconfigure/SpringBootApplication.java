package org.springframework.boot.autoconfigure;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.PARAMETER})
public @interface SpringBootApplication { String[] value() default {}; }
