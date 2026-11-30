package org.jetbrains.kotlin.gradle.declarative.compiler.checkers

import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirNamedFunctionChecker
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.declarations.utils.visibility
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.builder.buildLiteralExpression
import org.jetbrains.kotlin.fir.moduleData
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirFileSymbol
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.gradle.declarative.compiler.diagnostics.FirIosApplicationAnnotationDiagnostics
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.platform.isNative
import org.jetbrains.kotlin.types.ConstantValueKind

internal object FirIosApplicationAnnotationChecker : FirNamedFunctionChecker(MppCheckerKind.Platform) {

    private val UI_KIT_PACKAGE_NAME = FqName("platform.UIKit")

    private val DG_ANNOTATIONS_PACKAGE = FqName("org.jetbrains.kotlin.gradle.declarative.compiler.annotations")

    private val UI_VIEW_CONTROLLER = ClassId(UI_KIT_PACKAGE_NAME, Name.identifier("UIViewController"))

    private val IOS_APP_ENTRY_POINT = ClassId(DG_ANNOTATIONS_PACKAGE, Name.identifier("IosApplicationEntryPoint"))

    @OptIn(SymbolInternals::class)
    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirNamedFunction) {
        val entryPointAnnotation = declaration.annotations.find {
            // Expand typealiases if necessary
            it.toAnnotationClassIdSafe(context.session) == IOS_APP_ENTRY_POINT
        } ?: return

        val topLevelFile = context.containingDeclarations.lastOrNull() as? FirFileSymbol
            ?: return reporter.reportOn(declaration.source, FirIosApplicationAnnotationDiagnostics.MUST_BE_TOP_LEVEL_FUNCTION)

        val isPublic = declaration.visibility == Visibilities.Public
        if (!isPublic) return reporter.reportOn(declaration.source, FirIosApplicationAnnotationDiagnostics.MUST_BE_PUBLIC)

        val returnsUiViewController = declaration.symbol.resolvedReturnType.classId == UI_VIEW_CONTROLLER
        if (!returnsUiViewController) return reporter.reportOn(declaration.returnTypeRef.source, FirIosApplicationAnnotationDiagnostics.MUST_RETURN_UI_VIEW_CONTROLLER_TYPE)

        // Store the Swift qualified reference to the function declaration iff this is a metadata compilation
        val moduleData = context.session.moduleData
        if (moduleData.isCommon && moduleData.platform.isNative() && moduleData.name.asString().contains("iosMain")) {
            entryPointAnnotation.replaceArgumentMapping(buildAnnotationArgumentMapping {
                source = entryPointAnnotation.argumentMapping.source
                mapping.putAll(entryPointAnnotation.argumentMapping.mapping)
                mapping[Name.identifier("swiftReference")] = buildLiteralExpression(
                    source = null,
                    kind = ConstantValueKind.String,
                    value = "${topLevelFile.fir.name.removeSuffix(".kt")}Kt.${declaration.name.asString()}",
                    setType = true
                )
            })
        }
    }
}