package org.jetbrains.kotlin.gradle.declarative.compiler.checkers

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToStream
import kotlinx.serialization.json.put
import org.jetbrains.kotlin.descriptors.Visibilities
import org.jetbrains.kotlin.diagnostics.DiagnosticReporter
import org.jetbrains.kotlin.diagnostics.reportOn
import org.jetbrains.kotlin.fir.FirAnnotationContainer
import org.jetbrains.kotlin.fir.analysis.checkers.MppCheckerKind
import org.jetbrains.kotlin.fir.analysis.checkers.context.CheckerContext
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirNamedFunctionChecker
import org.jetbrains.kotlin.fir.declarations.FirNamedFunction
import org.jetbrains.kotlin.fir.declarations.toAnnotationClassIdSafe
import org.jetbrains.kotlin.fir.declarations.utils.compilerPluginMetadata
import org.jetbrains.kotlin.fir.declarations.utils.visibility
import org.jetbrains.kotlin.fir.expressions.FirAnnotation
import org.jetbrains.kotlin.fir.expressions.FirAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.FirLiteralExpression
import org.jetbrains.kotlin.fir.expressions.builder.FirAnnotationArgumentMappingBuilder
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotation
import org.jetbrains.kotlin.fir.expressions.builder.buildAnnotationArgumentMapping
import org.jetbrains.kotlin.fir.expressions.builder.buildLiteralExpression
import org.jetbrains.kotlin.fir.moduleData
import org.jetbrains.kotlin.fir.packageFqName
import org.jetbrains.kotlin.fir.plugin.createConeType
import org.jetbrains.kotlin.fir.resolve.FirResolvedSymbolOrigin
import org.jetbrains.kotlin.fir.symbols.SymbolInternals
import org.jetbrains.kotlin.fir.symbols.impl.FirFileSymbol
import org.jetbrains.kotlin.fir.types.builder.buildResolvedTypeRef
import org.jetbrains.kotlin.fir.types.classId
import org.jetbrains.kotlin.gradle.declarative.compiler.JetBrainsDeclarativeGradleCompilerPlugin.Companion.PLUGIN_ID
import org.jetbrains.kotlin.gradle.declarative.compiler.diagnostics.FirIosApplicationAnnotationDiagnostics
import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name
import org.jetbrains.kotlin.types.ConstantValueKind
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

@OptIn(SymbolInternals::class)
internal object FirIosApplicationAnnotationChecker : FirNamedFunctionChecker(MppCheckerKind.Platform) {

    private val UI_KIT_PACKAGE_NAME = FqName("platform.UIKit")

    private val KOTLIN_NATIVE_PACKAGE = FqName("kotlin.native")

    private val DG_ANNOTATIONS_PACKAGE = FqName("org.jetbrains.kotlin.gradle.declarative.compiler.annotations")

    private val UI_VIEW_CONTROLLER = ClassId(UI_KIT_PACKAGE_NAME, Name.identifier("UIViewController"))

    private val IOS_APP_ENTRY_POINT = ClassId(DG_ANNOTATIONS_PACKAGE, Name.identifier("IosApplicationEntryPoint"))

    private val OBJ_C_NAME = ClassId(KOTLIN_NATIVE_PACKAGE, Name.identifier("ObjCName"))

    private val SWIFT_NAME = Name.identifier("swiftName")

    private val APPLICATION_NAME = Name.identifier("applicationName")

    context(context: CheckerContext, reporter: DiagnosticReporter)
    override fun check(declaration: FirNamedFunction) {
        val entryPointAnnotation = declaration.findAnnotation(IOS_APP_ENTRY_POINT) ?: return

        val topLevelFile = (context.containingDeclarations.lastOrNull() as? FirFileSymbol).takeIf { declaration.dispatchReceiverType == null }
            ?: return reporter.reportOn(declaration.source, FirIosApplicationAnnotationDiagnostics.NOT_TOP_LEVEL_FUNCTION)

        val isPublic = declaration.visibility == Visibilities.Public
        if (!isPublic) return reporter.reportOn(declaration.source, FirIosApplicationAnnotationDiagnostics.NOT_PUBLIC)

        val noValueParameters = declaration.valueParameters.isEmpty()
        if (!noValueParameters) return declaration.valueParameters.forEach {
            reporter.reportOn(it.source, FirIosApplicationAnnotationDiagnostics.HAS_VALUE_PARAMETERS)
        }

        val noContextParameters = declaration.contextParameters.isEmpty()
        if (!noContextParameters) return declaration.contextParameters.forEach {
            reporter.reportOn(it.source, FirIosApplicationAnnotationDiagnostics.HAS_CONTEXT_PARAMETERS)
        }

        declaration.receiverParameter?.let {
            return reporter.reportOn(it.source, FirIosApplicationAnnotationDiagnostics.HAS_RECEIVER)
        }

        val noTypeArguments = declaration.typeParameters.isEmpty()
        if (!noTypeArguments) return declaration.typeParameters.forEach {
            reporter.reportOn(it.source, FirIosApplicationAnnotationDiagnostics.HAS_TYPE_ARGUMENTS)
        }

        val returnsUiViewController = declaration.symbol.resolvedReturnType.classId == UI_VIEW_CONTROLLER
        if (!returnsUiViewController) return reporter.reportOn(declaration.returnTypeRef.source, FirIosApplicationAnnotationDiagnostics.RETURNS_NOT_UI_VIEW_CONTROLLER_TYPE)

        // Append the entry point metadata to target-specific compilations
        if (!context.session.moduleData.isCommon) declaration.appendEntryPointMetadata(topLevelFile, entryPointAnnotation)
    }

    context(context: CheckerContext)
    private fun FirAnnotationContainer.findAnnotation(classId: ClassId): FirAnnotation? = annotations.find {
        // Expand typealiases if necessary
        it.toAnnotationClassIdSafe(context.session) == classId
    }

    private inline fun FirAnnotationContainer.replaceAnnotations(action: MutableList<FirAnnotation>.() -> Unit) =
        replaceAnnotations(buildList {
            addAll(annotations)
            action()
        })

    context(context: CheckerContext)
    private fun FirNamedFunction.findOrCreateObjCNameAnnotation(): FirAnnotation = findAnnotation(OBJ_C_NAME)
        ?: buildAnnotation {
            source = null
            useSiteTarget = null
            annotationTypeRef = buildResolvedTypeRef {
                source = null
                coneType = OBJ_C_NAME.createConeType(context.session)
                resolvedSymbolOrigin = FirResolvedSymbolOrigin.DefaultImport
            }
            argumentMapping = buildAnnotationArgumentMapping()
        }.apply annotation@{
            this@findOrCreateObjCNameAnnotation.replaceAnnotations {
                add(this@annotation)
            }
        }

    private fun String.mangle(containingFile: FirFileSymbol): String {
        // TODO: figure out a better naming scheme (possibly collect names of all public top-level functions with zero parameters and rename annotated duplicates)
        val data = containingFile.packageFqName.asString().toByteArray() + containingFile.fir.name.toByteArray() + toByteArray()
        val hash = MessageDigest.getInstance("MD5")
            .digest(data)
            .joinToString("") { byte -> "%02x".format(byte) }
        return "${this}_$hash"
    }

    private inline fun FirAnnotation.replaceArgumentMapping(action: FirAnnotationArgumentMappingBuilder.() -> Unit) =
        replaceArgumentMapping(buildAnnotationArgumentMapping {
            source = argumentMapping.source
            mapping.putAll(argumentMapping.mapping)
            action()
        })

    private fun FirAnnotationArgumentMapping.stringArgument(name: Name): String? = (mapping[name] as? FirLiteralExpression)
        ?.takeIf { it.kind == ConstantValueKind.String }
        ?.value as? String

    private fun FirAnnotationArgumentMappingBuilder.addStringArgument(name: Name, value: String) {
        mapping[name] = buildLiteralExpression(
            source = null,
            kind = ConstantValueKind.String,
            value = value,
            setType = true
        )
    }

    @OptIn(ExperimentalSerializationApi::class)
    context(context: CheckerContext)
    private fun FirNamedFunction.appendEntryPointMetadata(topLevelFile: FirFileSymbol, entryPointAnnotation: FirAnnotation) {
        val declarationName = name.asString()

        val objCNameAnnotation = findOrCreateObjCNameAnnotation()

        // Objective-C export does not support packages, so when encountering top-level functions, it does not distinguish
        // between declarations that share the same name, and are located in files that also share the same name
        //
        // By default, their names will get mangled such that it is still possible to export them, but the order in which
        // it happens depends on the order in which the compiler visits the individual source files, and is unspecified
        //
        // Solution: we mangle the package name into the Swift name inside an @ObjCName annotation which the export
        // will recognize
        // - Note: This is done for all annotated functions!
        //
        // For more info, see: https://kotlinlang.org/docs/native-objc-interop.html#name-translation
        val swiftName = objCNameAnnotation.argumentMapping.stringArgument(SWIFT_NAME) ?: declarationName
        val mangledName = swiftName.mangle(topLevelFile)
        objCNameAnnotation.replaceArgumentMapping {
            addStringArgument(SWIFT_NAME, mangledName)
        }

        compilerPluginMetadata = (compilerPluginMetadata?.toMutableMap() ?: mutableMapOf()).apply {
            val data = buildJsonObject {
                entryPointAnnotation.argumentMapping.stringArgument(APPLICATION_NAME)?.let {
                    put("applicationName", it)
                }

                // We need to preserve the qualified Kotlin reference to the declaration for entry point filtering
                put("kotlinReference", "${topLevelFile.packageFqName.asString()}.$declarationName")

                // We need to preserve the qualified Swift reference to the declaration in the exported Objective-C
                // interface, since this information is not provided by the compiler (e.g. in the compiler KLIB or anywhere)
                put("swiftReference", "${topLevelFile.fir.name.removeSuffix(".kt")}Kt.$mangledName")
            }
            put(PLUGIN_ID, ByteArrayOutputStream().apply { Json.encodeToStream(data, this) }.toByteArray())
        }
    }
}