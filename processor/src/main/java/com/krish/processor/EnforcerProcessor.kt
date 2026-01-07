package com.krish.processor

import com.google.devtools.ksp.processing.KSPLogger
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSClassDeclaration

class EnforcerProcessor(private val logger: KSPLogger): SymbolProcessor {
    private val ACTIVITY_FQN = "android.app.Activity"
    private val FRAGMENT_FQN = "androidx.fragment.app.Fragment"

    // Replace these with your actual base class package paths
    private val BASE_ACTIVITY_FQN = "com.example.base.SupportBaseActivity"
    private val BASE_FRAGMENT_FQN = "com.example.base.SupportBaseFragment"

    override fun process(resolver: Resolver): List<KSAnnotated> {
        // We scan all new files being compiled
        val allFiles = resolver.getAllFiles()

        allFiles.forEach { file ->
            file.declarations
                .filterIsInstance<KSClassDeclaration>()
                .forEach { classDecl ->
//                    println("Checking class: ${classDecl.simpleName.asString()} fqn: ${classDecl.qualifiedName?.asString()}")
                    checkInheritance(classDecl)
                }
        }

        return emptyList()
    }

    private fun checkInheritance(classDecl: KSClassDeclaration) {
        // Skip checking the base classes themselves, otherwise we get an infinite loop/error
        val currentFqn = classDecl.qualifiedName?.asString()
        println("Checking class: ${classDecl.simpleName.asString()} fqn: $currentFqn")
        if (currentFqn == BASE_ACTIVITY_FQN || currentFqn == BASE_FRAGMENT_FQN) return

        // Get the list of all superclasses
        val superTypes = classDecl.superTypes.map {
            println("Checking super types class: ${it.resolve().declaration.qualifiedName?.asString() }")
            it.resolve() }.toList()

        val isActivity = superTypes.any { it.declaration.qualifiedName?.asString() == ACTIVITY_FQN }
        val isFragment = superTypes.any { it.declaration.qualifiedName?.asString() == FRAGMENT_FQN }

        if (isActivity) {
            println("Class ${classDecl.simpleName.asString()} is an Activity")
            val extendsCorrectBase = superTypes.any { it.declaration.qualifiedName?.asString() == BASE_ACTIVITY_FQN }
            if (!extendsCorrectBase) {
                logger.error(
                    "❌ ARCHITECTURE ERROR: ${classDecl.simpleName.asString()} must extend SupportBaseActivity",
                    classDecl
                )
            }
        }

        if (isFragment) {
            println("Class ${classDecl.simpleName.asString()} is a Fragment")
            val extendsCorrectBase = superTypes.any { it.declaration.qualifiedName?.asString() == BASE_FRAGMENT_FQN }
            if (!extendsCorrectBase) {
                logger.error(
                    "❌ ARCHITECTURE ERROR: ${classDecl.simpleName.asString()} must extend SupportBaseFragment",
                    classDecl
                )
            }
        }
    }
}