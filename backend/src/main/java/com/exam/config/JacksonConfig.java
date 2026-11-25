package com.exam.config;

import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * 全局时间格式统一：yyyy-MM-dd HH:mm:ss / yyyy-MM-dd / HH:mm:ss
 * 用 serializerByType 注册而不是 builder.modules(...)，后者会整体替换掉
 * Spring Boot 自动装配的 JavaTimeModule，导致 LocalTime 序列化失败。
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter T = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return builder -> {
            builder.serializerByType(LocalDateTime.class,
                    new com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer(DT));
            builder.deserializerByType(LocalDateTime.class,
                    new com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer(DT));
            builder.serializerByType(LocalDate.class,
                    new com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer(D));
            builder.deserializerByType(LocalDate.class,
                    new com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer(D));
            builder.serializerByType(LocalTime.class,
                    new com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer(T));
            builder.deserializerByType(LocalTime.class,
                    new com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer(T));
        };
    }
}
