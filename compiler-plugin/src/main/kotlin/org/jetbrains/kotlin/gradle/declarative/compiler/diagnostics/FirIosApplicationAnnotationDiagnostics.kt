package org.jetbrains.kotlin.gradle.declarative.compiler.diagnostics

import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactory0
import org.jetbrains.kotlin.diagnostics.KtDiagnosticFactoryToRendererMap
import org.jetbrains.kotlin.diagnostics.KtDiagnosticsContainer
import org.jetbrains.kotlin.diagnostics.error0
import org.jetbrains.kotlin.diagnostics.rendering.BaseDiagnosticRendererFactory
import org.jetbrains.kotlin.psi.KtElement

internal object FirIosApplicationAnnotationDiagnostics  : KtDiagnosticsContainer() {

    val NOT_TOP_LEVEL_FUNCTION: KtDiagnosticFactory0 by error0<KtElement>()

    val NOT_PUBLIC: KtDiagnosticFactory0 by error0<KtElement>()

    val HAS_VALUE_PARAMETERS: KtDiagnosticFactory0 by error0<KtElement>()

    val HAS_CONTEXT_PARAMETERS: KtDiagnosticFactory0 by error0<KtElement>()

    val HAS_RECEIVER: KtDiagnosticFactory0 by error0<KtElement>()

    val HAS_TYPE_ARGUMENTS: KtDiagnosticFactory0 by error0<KtElement>()

    val RETURNS_NOT_UI_VIEW_CONTROLLER_TYPE: KtDiagnosticFactory0 by error0<KtElement>()

    override fun getRendererFactory(): BaseDiagnosticRendererFactory = object : BaseDiagnosticRendererFactory() {
        override val MAP by KtDiagnosticFactoryToRendererMap("JetBrains Declarative Gradle Ios Application Annotation Diagnostics") {
            it.put(
                NOT_TOP_LEVEL_FUNCTION,
                "@IosApplicationEntryPoint is only applicable to top-level functions."
            )
            it.put(
                NOT_PUBLIC,
                "Functions annotated with @IosApplicationEntryPoint must be public."
            )
            it.put(
                HAS_VALUE_PARAMETERS,
                "Functions annotated with @IosApplicationEntryPoint cannot have value parameters."
            )
            it.put(
                HAS_CONTEXT_PARAMETERS,
                "Functions annotated with @IosApplicationEntryPoint cannot have context parameters."
            )
            it.put(
                HAS_RECEIVER,
                "Functions annotated with @IosApplicationEntryPoint cannot have a receiver."
            )
            it.put(
                HAS_TYPE_ARGUMENTS,
                "Functions annotated with @IosApplicationEntryPoint cannot have type arguments."
            )
            it.put(
                RETURNS_NOT_UI_VIEW_CONTROLLER_TYPE,
                "Functions annotated with @IosApplicationEntryPoint must explicitly return an UIViewController instance."
            )
        }
    }
}