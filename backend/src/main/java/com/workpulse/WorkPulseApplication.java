package com.workpulse;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication; import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication @EnableScheduling
public class WorkPulseApplication { public static void main(String[] a) { SpringApplication.run(WorkPulseApplication.class, a); } }
