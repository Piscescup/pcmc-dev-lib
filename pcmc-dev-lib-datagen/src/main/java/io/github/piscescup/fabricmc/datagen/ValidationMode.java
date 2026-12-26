package io.github.piscescup.fabricmc.datagen;

import org.slf4j.LoggerFactory;

import java.util.Collection;

/** Additional checks performed on this collector's data. Native provider checks always apply. */
public enum ValidationMode {
    /** Keep the standard Minecraft and Fabric checks only. */
    NONE,
    /** Log additional problems without aborting generation. */
    WARN,
    /** Fail generation when any additional problem is found. */
    STRICT;

    void report(Collection<String> problems) {
        if (this == NONE || problems.isEmpty()) return;
        String details = "\n - " + String.join("\n - ", problems.stream().sorted().distinct().toList());
        if (this == STRICT) throw new IllegalStateException("PCMC data generation validation failed" + details);
        LoggerFactory.getLogger(DataGenerationValidator.class).warn("PCMC data generation warnings{}", details);
    }
}
