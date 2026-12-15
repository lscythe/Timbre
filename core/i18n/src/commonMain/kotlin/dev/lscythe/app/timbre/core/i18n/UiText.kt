/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.core.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DEFAULT_JOIN_SEPARATOR = " · "

@Immutable
sealed interface UiText {
    @Immutable
    data class Resource(
        val res: StringResource,
        val args: ImmutableList<Any> = persistentListOf(),
    ) : UiText {
        constructor(
            res: StringResource,
            vararg args: Any,
        ) : this(res = res, args = args.toList().toImmutableList())
    }

    @Immutable
    data class Plural(
        val res: PluralStringResource,
        val quantity: Int,
        val args: ImmutableList<Any> = persistentListOf(),
    ) : UiText {
        constructor(
            res: PluralStringResource,
            quantity: Int,
            vararg args: Any,
        ) : this(res = res, quantity = quantity, args = args.toList().toImmutableList())
    }

    @Immutable data class Dynamic(val value: String) : UiText

    @Immutable
    data class Joined(
        val parts: ImmutableList<UiText>,
        val separator: String = DEFAULT_JOIN_SEPARATOR,
    ) : UiText {
        constructor(
            vararg parts: UiText,
            separator: String = DEFAULT_JOIN_SEPARATOR,
        ) : this(parts = parts.toList().toImmutableList(), separator = separator)
    }
}

@Composable
fun UiText.asString(): String =
    when (this) {
        is UiText.Dynamic -> value
        is UiText.Resource -> resolveResourceComposable()
        is UiText.Plural -> resolvePluralComposable()
        is UiText.Joined ->
            parts.map { it.asString() }.filter(String::isNotEmpty).joinToString(separator)
    }

@Composable
@Suppress("SpreadOperator")
private fun UiText.Resource.resolveResourceComposable(): String =
    if (args.isEmpty()) {
        stringResource(res)
    } else {
        val resolvedArgs = Array(args.size) { index -> resolveArgComposable(args[index]) }
        stringResource(res, *resolvedArgs)
    }

@Composable
@Suppress("SpreadOperator")
private fun UiText.Plural.resolvePluralComposable(): String =
    if (args.isEmpty()) {
        pluralStringResource(res, quantity)
    } else {
        val resolvedArgs = Array(args.size) { index -> resolveArgComposable(args[index]) }
        pluralStringResource(res, quantity, *resolvedArgs)
    }

suspend fun UiText.resolve(environment: ResourceEnvironment? = null): String =
    when (this) {
        is UiText.Dynamic -> value
        is UiText.Resource -> resolveResource(environment)
        is UiText.Plural -> resolvePlural(environment)
        is UiText.Joined ->
            parts.map { it.resolve(environment) }.filter(String::isNotEmpty).joinToString(separator)
    }

@Suppress("SpreadOperator")
private suspend fun UiText.Resource.resolveResource(environment: ResourceEnvironment?): String {
    if (args.isEmpty()) {
        return if (environment == null) getString(res) else getString(environment, res)
    }
    val resolvedArgs = Array(args.size) { index -> resolveArgSuspend(args[index], environment) }
    return if (environment == null) {
        getString(res, *resolvedArgs)
    } else {
        getString(environment, res, *resolvedArgs)
    }
}

@Suppress("SpreadOperator")
private suspend fun UiText.Plural.resolvePlural(environment: ResourceEnvironment?): String {
    if (args.isEmpty()) {
        return if (environment == null) {
            getPluralString(res, quantity)
        } else {
            getPluralString(environment, res, quantity)
        }
    }
    val resolvedArgs = Array(args.size) { index -> resolveArgSuspend(args[index], environment) }
    return if (environment == null) {
        getPluralString(res, quantity, *resolvedArgs)
    } else {
        getPluralString(environment, res, quantity, *resolvedArgs)
    }
}

@Composable
private fun resolveArgComposable(arg: Any): Any = if (arg is UiText) arg.asString() else arg

private suspend fun resolveArgSuspend(arg: Any, environment: ResourceEnvironment?): Any =
    if (arg is UiText) arg.resolve(environment) else arg
