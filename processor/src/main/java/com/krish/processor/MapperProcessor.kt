package com.krish.processor

import com.google.devtools.ksp.KspExperimental
import com.google.devtools.ksp.getAnnotationsByType
import com.google.devtools.ksp.processing.*
import com.google.devtools.ksp.symbol.*
import com.squareup.kotlinpoet.*
import com.squareup.kotlinpoet.ksp.toClassName
import com.squareup.kotlinpoet.ksp.toTypeName
import com.squareup.kotlinpoet.ksp.writeTo
import com.krish.annotations.MapTo

class MapperProcessor(private val codeGenerator: CodeGenerator, private val logger: KSPLogger): SymbolProcessor {

    override fun process(resolver: Resolver): List<KSAnnotated> {
        val symbols = resolver.getSymbolsWithAnnotation(MapTo::class.qualifiedName!!)
            .filterIsInstance<KSClassDeclaration>()

        symbols.forEach { sourceClass ->
            // 1. Get the Target Class from the annotation
            // We look at the argument of @MapTo(Target::class)
            val annotation = sourceClass.annotations.find {
                it.shortName.asString() == MapTo::class.simpleName
            }
            val targetType = annotation?.arguments?.firstOrNull()?.value as? KSType
            val targetClass = targetType?.declaration as? KSClassDeclaration

            if (targetClass != null) {
                generateMapper(sourceClass, targetClass)
            }
        }
        return emptyList()
    }

    private fun generateMapper(sourceClass: KSClassDeclaration, targetClass: KSClassDeclaration) {
        val packageName = sourceClass.packageName.asString()
        val sourceClassName = sourceClass.toClassName()
        val targetClassName = targetClass.toClassName()

        // 2. Get properties of Source and Target
        val sourceProps = sourceClass.getAllProperties().associateBy { it.simpleName.asString() }
        val targetConstructor = targetClass.primaryConstructor
        if (targetConstructor == null) {
            logger.error("Target class must have a primary constructor", targetClass)
            return
        }

        val mapInstructions = mutableListOf<String>()

        // 3. Match Target Constructor Parameters with Source Properties
        targetConstructor.parameters.forEach { param ->
            val name = param.name?.asString() ?: ""
            val sourceProp = sourceProps[name]

            if (sourceProp == null) {
                logger.error("Property '$name' required by ${targetClass.simpleName.asString()} missing in ${sourceClass.simpleName.asString()}", sourceClass)
                return
            }

            // 4. TYPE RESOLUTION: Ensure types match
            val sourceType = sourceProp.type.resolve()
            val targetType = param.type.resolve()

            if (!targetType.isAssignableFrom(sourceType)) {
                logger.error("Type mismatch for '$name': Source is $sourceType, Target expects $targetType", sourceProp)
                return
            }

            mapInstructions.add("$name = this.$name")
        }

        // 5. Generate Extension Function using KotlinPoet
        val fileSpec = FileSpec.builder(packageName, "${sourceClass.simpleName.asString()}Mapper")
            .addFunction(
                FunSpec.builder("to${targetClass.simpleName.asString()}")
                    .receiver(sourceClassName)
                    .returns(targetClassName)
                    .addStatement(
                        "return %T(\n⇥%L\n⇤)",
                        targetClassName,
                        mapInstructions.joinToString(",\n")
                    )
                    .build()
            )
            .build()

        fileSpec.writeTo(codeGenerator, false)
    }
}