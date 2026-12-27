package net.matsudamper.money.backend.base

import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.runtimetelemetry.RuntimeTelemetry
import io.opentelemetry.sdk.autoconfigure.AutoConfiguredOpenTelemetrySdk

public object OpenTelemetryInitializer {
    private var sdk: OpenTelemetry? = null

    public fun initialize(): OpenTelemetry {
        // database の意味規約は新仕様（stable）で出力する
        System.setProperty("otel.semconv-stability.opt-in", "database")

        val openTelemetry = AutoConfiguredOpenTelemetrySdk.builder()
            .addPropertiesSupplier {
                mapOf(
                    "otel.exporter.otlp.protocol" to "http/protobuf",
                )
            }
            .addSpanExporterCustomizer { exporter, _ -> FilteringSpanExporter(exporter) }
            .build()
            .openTelemetrySdk

        val runtimeTelemetry = RuntimeTelemetry.create(openTelemetry)

        sdk = openTelemetry

        Runtime.getRuntime().addShutdownHook(Thread { runtimeTelemetry.close() })
        Runtime.getRuntime().addShutdownHook(Thread { openTelemetry.close() })

        return openTelemetry
    }

    public fun get(): OpenTelemetry {
        return checkNotNull(sdk) { "OpenTelemetry SDK has not been initialized" }
    }
}
