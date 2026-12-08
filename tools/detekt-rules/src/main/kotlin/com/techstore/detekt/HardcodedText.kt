package com.techstore.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtLiteralStringTemplateEntry
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.KtWhenCondition
import org.jetbrains.kotlin.psi.psiUtil.parents

private val accessibilityTexts = setOf("contentDescription", "stateDescription")
private val joiningOperators = setOf(KtTokens.PLUS, KtTokens.ELVIS)

/** Los textos de interfaz salen de strings.xml (docs/02 §11.1). */
class HardcodedText(
    config: Config,
) : Rule(config, "Usa stringResource y strings.xml en lugar de un texto escrito en el componente") {
    override fun visitStringTemplateExpression(expression: KtStringTemplateExpression) {
        super.visitStringTemplateExpression(expression)
        if (expression.hasWords() && expression.isInScreen() && expression.isShown()) {
            report(Finding(Entity.from(expression), description))
        }
    }

    private fun KtStringTemplateExpression.hasWords() =
        entries.filterIsInstance<KtLiteralStringTemplateEntry>().any { entry -> entry.text.any(Char::isLetter) }

    private fun KtStringTemplateExpression.isInScreen(): Boolean {
        val annotations =
            parents
                .filterIsInstance<KtNamedFunction>()
                .flatMap { it.annotationEntries }
                .map { it.shortName?.asString().orEmpty() }
                .toList()
        return "Composable" in annotations && annotations.none { "Preview" in it }
    }

    /** Sube desde el texto hasta saber si llega a un componente o a una descripción de accesibilidad. */
    private fun KtStringTemplateExpression.isShown(): Boolean =
        parents.firstNotNullOfOrNull { parent ->
            when (parent) {
                is KtValueArgument -> parent.isShown()
                is KtBinaryExpression -> if (parent.operationToken in joiningOperators) null else parent.isShown()
                is KtLambdaExpression, is KtWhenCondition, is KtNamedFunction -> false
                else -> null
            }
        } ?: false

    private fun KtValueArgument.isShown(): Boolean {
        val call =
            parents
                .filterIsInstance<KtCallExpression>()
                .firstOrNull()
                ?.calleeExpression
                ?.text
                .orEmpty()
        val isComponent = call.firstOrNull()?.isUpperCase() == true && !call.endsWith("Exception")
        // `label` solo nombra animaciones para las herramientas
        return isComponent && getArgumentName()?.asName?.asString() != "label"
    }

    private fun KtBinaryExpression.isShown() =
        operationToken == KtTokens.EQ && left?.text?.substringAfterLast('.') in accessibilityTexts
}
