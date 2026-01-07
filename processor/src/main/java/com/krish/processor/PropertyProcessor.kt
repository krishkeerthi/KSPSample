package com.krish.processor

import com.krish.annotations.LogProperties
import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*
import com.google.devtools.ksp.validate
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.TypeSpec
import java.io.OutputStream
import java.io.OutputStreamWriter
import javax.annotation.processing.Filer

class PropertyProcessor(
    private val codeGenerator: CodeGenerator,
    private val logger: KSPLogger
) : SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        // 1. Find all classes annotated with @LogProperties
        val symbols = resolver.getSymbolsWithAnnotation(LogProperties::class.qualifiedName!!)
            .filterIsInstance<KSClassDeclaration>()

        // 2. Separate valid symbols from invalid ones
        val unableToProcess = symbols.filterNot { it.validate() }

        symbols.filter { it.validate() }.forEach { classDeclaration ->
            generateCode(classDeclaration)
        }

        return unableToProcess.toList()
    }

    private fun generateCode(classDeclaration: KSClassDeclaration) {
        val packageName = classDeclaration.packageName.asString()
        val className = classDeclaration.simpleName.asString()
        val generatedClassName = "${className}GeneratedLogger"

        // A human-friendly comma-separated list for printing.
        val propertiesForPrinting = classDeclaration.getAllProperties()
            .map { it.simpleName.asString() }
            .joinToString(", ")

        val method = FunSpec.builder("log")
            .addStatement("println(%S)", "Properties of $className are: $propertiesForPrinting")
            .build()

        val type = TypeSpec.classBuilder("$generatedClassName")
            .addFunction(method)
            .build()

        val file = FileSpec.builder(packageName, generatedClassName)
            .addType(type)
            .build()



        // Create the file
        val out: OutputStream = codeGenerator.createNewFile(
            dependencies = Dependencies(false, classDeclaration.containingFile!!),
            packageName = packageName,
            fileName = generatedClassName
        )

        out.use { outputStream ->
            OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
                file.writeTo(writer)
            }
        }
//
//        val fileContent = """
//            package $packageName
//
//            object $generatedClassName {
//                fun log() {
//                    println("Properties of $className are: $propertiesForPrinting")
//                }
//            }
//        """.trimIndent()
//
//        file.write(fileContent.toByteArray())
//        file.close()
    }
}