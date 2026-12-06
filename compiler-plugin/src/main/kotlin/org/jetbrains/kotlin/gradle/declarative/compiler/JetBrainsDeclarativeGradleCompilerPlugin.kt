package org.jetbrains.kotlin.gradle.declarative.compiler

import org.jetbrains.kotlin.backend.common.extensions.IrGenerationExtension
import org.jetbrains.kotlin.backend.common.extensions.IrPluginContext
import org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar
import org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi
import org.jetbrains.kotlin.config.CompilerConfiguration
import org.jetbrains.kotlin.fir.FirSession
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.DeclarationCheckers
import org.jetbrains.kotlin.fir.analysis.checkers.declaration.FirNamedFunctionChecker
import org.jetbrains.kotlin.fir.analysis.extensions.FirAdditionalCheckersExtension
import org.jetbrains.kotlin.fir.backend.FirMetadataSource
import org.jetbrains.kotlin.fir.declarations.utils.compilerPluginMetadata
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrar
import org.jetbrains.kotlin.fir.extensions.FirExtensionRegistrarAdapter
import org.jetbrains.kotlin.gradle.declarative.compiler.diagnostics.FirIosApplicationAnnotationDiagnostics
import org.jetbrains.kotlin.gradle.declarative.compiler.checkers.FirIosApplicationAnnotationChecker
import org.jetbrains.kotlin.ir.declarations.IrClass
import org.jetbrains.kotlin.ir.declarations.IrFile
import org.jetbrains.kotlin.ir.declarations.IrModuleFragment
import org.jetbrains.kotlin.ir.declarations.IrSimpleFunction
import org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI
import org.jetbrains.kotlin.ir.util.isFileClass
import org.jetbrains.kotlin.ir.visitors.IrVisitorVoid
import org.jetbrains.kotlin.ir.visitors.acceptChildrenVoid
import org.jetbrains.kotlin.ir.visitors.acceptVoid

@OptIn(ExperimentalCompilerApi::class)
public class JetBrainsDeclarativeGradleCompilerPlugin : CompilerPluginRegistrar() {

    override val pluginId: String = PLUGIN_ID

    override val supportsK2: Boolean = true

    override fun ExtensionStorage.registerExtensions(configuration: CompilerConfiguration) {
        FirExtensionRegistrarAdapter.registerExtension(object : FirExtensionRegistrar() {
            override fun ExtensionRegistrarContext.configurePlugin() {
                +{ session: FirSession ->
                    object : FirAdditionalCheckersExtension(session) {
                        override val declarationCheckers: DeclarationCheckers = object : DeclarationCheckers() {
                            override val namedFunctionCheckers: Set<FirNamedFunctionChecker> get() = setOf(
                                FirIosApplicationAnnotationChecker,
                            )
                        }
                    }
                }
                registerDiagnosticContainers(FirIosApplicationAnnotationDiagnostics)
            }
        })
        IrGenerationExtension.registerExtension(object : IrGenerationExtension {
            override fun generate(moduleFragment: IrModuleFragment, pluginContext: IrPluginContext) {
                moduleFragment.acceptChildrenVoid(object : IrVisitorVoid() {
                    @OptIn(UnsafeDuringIrConstructionAPI::class)
                    override fun visitFile(declaration: IrFile) = declaration.declarations.forEach {
                        it.acceptVoid(this)
                    }

                    @OptIn(UnsafeDuringIrConstructionAPI::class)
                    override fun visitClass(declaration: IrClass) = when (declaration.isFileClass) {
                        true -> declaration.declarations.forEach { it.acceptVoid(this) }
                        false -> Unit
                    }

                    override fun visitSimpleFunction(declaration: IrSimpleFunction) {
                        val firDeclaration = (declaration.metadata as? FirMetadataSource.Function)?.fir ?: return
                        val entryPointMetadata = firDeclaration.compilerPluginMetadata?.get(PLUGIN_ID) ?: return
                        pluginContext.metadataDeclarationRegistrar
                            .addCustomMetadataExtension(declaration, PLUGIN_ID, entryPointMetadata)
                    }
                })
            }
        })
    }

    public companion object {
        public const val PLUGIN_ID: String = "org.jetbrains.kotlin.gradle.declarative.compiler"
    }
}