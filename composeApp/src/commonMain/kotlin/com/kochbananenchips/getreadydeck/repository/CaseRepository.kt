package com.kochbananenchips.getreadydeck.repository

import com.kochbananenchips.getreadydeck.model.Case
import com.kochbananenchips.getreadydeck.model.CaseSerializer
import com.kochbananenchips.getreadydeck.model.MultipleChoiceCase
import com.kochbananenchips.getreadydeck.model.FillInTheBlankCase
import com.kochbananenchips.getreadydeck.model.ImageChoiceCase
import com.kochbananenchips.getreadydeck.model.ImageOption
import com.kochbananenchips.getreadydeck.model.SelfEvaluatedCase
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CaseRepository {
    suspend fun getCases(): List<Case>
    suspend fun saveCase(case: Case)
}

class FileCaseRepository(
    private val storageDir: String,
    private val fileSystem: FileSystem = FileSystem.SYSTEM
) : CaseRepository {

    private val filePath = "$storageDir/cases.json".toPath()
    private val mutex = Mutex()
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val defaultCases = listOf(
        MultipleChoiceCase(
            id = "kb_const",
            question = "What is the primary advantage of using 'const val' over 'val' in Kotlin?",
            options = listOf(
                "It allows the variable to be reassigned at runtime",
                "It is a compile-time constant, eliminating runtime allocation and function call overhead",
                "It automatically makes the variable private to the containing class",
                "It allows lazy initialization of the variable"
            ),
            correctIndices = listOf(1),
            explanation = "const val is a compile-time constant. Its value is replaced directly in the bytecode wherever it is referenced, avoiding any runtime memory allocation or getter method call overhead.",
            category = "Kotlin Basics"
        ),
        SelfEvaluatedCase(
            id = "kb_lateinit_lazy",
            question = "Explain 3 main differences between lateinit and lazy in Kotlin.",
            expectedAnswersCount = 3,
            solutions = listOf(
                "lateinit can only be used with var, lazy can only be used with val",
                "lateinit does not support primitive or nullable types, lazy supports any type",
                "lateinit must be initialized manually, lazy is initialized automatically on first access",
                "lazy is thread-safe by default (configurable), lateinit does not handle concurrency directly"
            ),
            explanation = "lateinit is used for late initialization of mutable properties (var), whereas lazy is used for lazy initialization of read-only properties (val) on first access.",
            category = "Kotlin Basics"
        ),
        FillInTheBlankCase(
            id = "kb_init_block",
            textWithBlanks = "In Kotlin, secondary constructors must delegate to the primary constructor, and initialization code blocks are run in the order they appear using the [blank] keyword.",
            options = listOf("init", "constructor", "create", "setup"),
            correctAnswers = listOf("init"),
            explanation = "The init block is used for executing initialization code. It runs immediately after the primary constructor is called, in the order it is defined.",
            category = "Kotlin Basics"
        ),
        MultipleChoiceCase(
            id = "kb_equals",
            question = "What is the difference between == and === in Kotlin?",
            options = listOf(
                "== checks reference equality, === checks structural equality",
                "== checks structural equality (calling equals()), === checks reference identity (whether they point to the same object)",
                "There is no difference, they are compile-time aliases",
                "== is only for primitive types, === is for complex object types"
            ),
            correctIndices = listOf(1),
            explanation = "== calls equals() for structural equality checks. === checks reference identity (whether both variables point to the exact same object in memory).",
            category = "Kotlin Basics"
        ),
        FillInTheBlankCase(
            id = "kb_val_var",
            textWithBlanks = "In Kotlin, a variable declared with [blank] is read-only (immutable reference), whereas a variable declared with [blank] is mutable.",
            options = listOf("val", "var", "const", "final"),
            correctAnswers = listOf("val", "var"),
            explanation = "val stands for value (read-only reference) while var stands for variable (mutable reference and value).",
            category = "Kotlin Basics"
        ),
        SelfEvaluatedCase(
            id = "kb_visibility",
            question = "Name the 4 visibility modifiers available in Kotlin.",
            expectedAnswersCount = 4,
            solutions = listOf(
                "public (visible everywhere, default)",
                "private (visible only inside the declaring file or class)",
                "protected (visible inside the class and its subclasses)",
                "internal (visible inside the same compilation module)"
            ),
            explanation = "Kotlin provides public, private, protected, and internal. Unlike Java, the default is public, and internal is used for module-level scoping.",
            category = "Kotlin Basics"
        ),
        MultipleChoiceCase(
            id = "kb_elvis",
            question = "What does the Elvis operator (?:) do in Kotlin?",
            options = listOf(
                "It throws a NullPointerException if the operand is null",
                "It provides a fallback/default value if the left expression evaluates to null",
                "It acts as a ternary operator like in Java",
                "It marks a variable as nullable"
            ),
            correctIndices = listOf(1),
            explanation = "The Elvis operator expression 'a ?: b' returns 'a' if it is not null, otherwise it evaluates and returns the fallback value 'b'.",
            category = "Kotlin Basics"
        ),
        MultipleChoiceCase(
            id = "ka_inline",
            question = "What is the primary purpose of declaring a function as 'inline' in Kotlin?",
            options = listOf(
                "It forces the function to execute on a background thread",
                "It copies the function's bytecode directly to the calling site, avoiding call-stack and closure allocations for lambdas",
                "It allows the function to call private members of class",
                "It makes the function compile-time safe"
            ),
            correctIndices = listOf(1),
            explanation = "inline copy-pastes the bytecode of both the function and any passed lambdas directly to where it is called, eliminating the runtime object allocation overhead of lambda parameters.",
            category = "Kotlin Advanced"
        ),
        SelfEvaluatedCase(
            id = "ka_noinline_crossinline",
            question = "Explain the difference between noinline and crossinline when writing inline functions.",
            expectedAnswersCount = 2,
            solutions = listOf(
                "noinline: indicates that a specific lambda parameter should NOT be inlined, retaining it as a regular object",
                "crossinline: indicates that the lambda will be inlined but cannot use non-local returns to exit the enclosing function",
                "noinline allows storing the lambda as a variable, crossinline does not due to direct code inlining"
            ),
            explanation = "noinline excludes a lambda parameter from inlining so it can be stored or passed around. crossinline inlines the lambda but prohibits non-local returns when executed inside a nested execution context.",
            category = "Kotlin Advanced"
        ),
        FillInTheBlankCase(
            id = "ka_companion",
            textWithBlanks = "To define a member inside a class that is tied to the class lifecycle rather than instances, you use a [blank] object.",
            options = listOf("companion", "static", "singleton", "inner"),
            correctAnswers = listOf("companion"),
            explanation = "companion objects allow declaring functions and properties that can be called directly using the class name, similar to static members in Java.",
            category = "Kotlin Advanced"
        ),
        MultipleChoiceCase(
            id = "ka_extension",
            question = "How do extension functions work under the hood in Kotlin?",
            options = listOf(
                "They modify the original class bytecode dynamically at runtime",
                "They are resolved statically as static methods accepting the receiver object as the first parameter",
                "They use Java reflection internally",
                "They extend the class virtual table (vtable)"
            ),
            correctIndices = listOf(1),
            explanation = "Extension functions are syntactical sugar; the compiler translates them to static methods that accept an instance of the receiver class as an argument. They do not modify the actual class structure.",
            category = "Kotlin Advanced"
        ),
        MultipleChoiceCase(
            id = "ka_reified",
            question = "What does the 'reified' keyword enable inside inline functions in Kotlin?",
            options = listOf(
                "It allows calling private constructors",
                "It preserves the type parameter at runtime, allowing type checks (is, as) and reflection on T",
                "It automatically runs the code on a separate dispatcher",
                "It converts Java classes to Kotlin"
            ),
            correctIndices = listOf(1),
            explanation = "reified types are only available inside inline functions. It causes the compiler to replace the type parameter T with the actual type at the calling site, making T accessible at runtime (no type erasure).",
            category = "Kotlin Advanced"
        ),
        SelfEvaluatedCase(
            id = "ka_sealed",
            question = "Name 3 characteristics or advantages of using Sealed Classes in Kotlin and Android.",
            expectedAnswersCount = 3,
            solutions = listOf(
                "Closed class hierarchy (all subclasses are known at compile time)",
                "Supports exhaustive branching in when expressions (no else branch required)",
                "Can hold instance-specific state in subclasses (unlike Enums)",
                "Commonly used in Android to represent UI state (e.g. Loading, Success, Error)"
            ),
            explanation = "Sealed classes represent restricted class hierarchies. Their subclasses are known compile-time, enabling compiler-checked exhaustive when branches and clean representation of UI state in Android.",
            category = "Kotlin Advanced"
        ),
        SelfEvaluatedCase(
            id = "sf_scope_funcs",
            question = "Explain the return value and the receiver object reference (it vs this) for apply, let, and also.",
            expectedAnswersCount = 3,
            solutions = listOf(
                "apply: returns the receiver object, referenced as 'this' (useful for object configuration)",
                "let: returns the lambda result, referenced as 'it' (useful for null-checks)",
                "also: returns the receiver object, referenced as 'it' (useful for side effects/logging)"
            ),
            explanation = "apply and also return the receiver object, allowing chaining. let returns the lambda result. apply references the object as this, while let and also reference it as it.",
            category = "Scope Functions"
        ),
        FillInTheBlankCase(
            id = "sf_apply_with",
            textWithBlanks = "To configure an object using its builder-like properties and return the object itself, use [blank]. To call multiple methods on an object without repeating its name but return the lambda result, use [blank].",
            options = listOf("apply", "with", "let", "also"),
            correctAnswers = listOf("apply", "with"),
            explanation = "apply is an extension function that returns the receiver. with is a regular function taking the receiver as an argument and returning the lambda result.",
            category = "Scope Functions"
        ),
        MultipleChoiceCase(
            id = "kc_duplicates",
            question = "What is the simplest way to remove duplicate elements from an Array or List in Kotlin?",
            options = listOf(
                "Run a nested loop manually checking elements",
                "Call .distinct() or .toSet() on the collection",
                "Convert it to a Map and back",
                "Call .filterIndexed()"
            ),
            correctIndices = listOf(1),
            explanation = ".distinct() returns a list containing only distinct elements, preserving their original order. .toSet() converts it to a Set which inherently rejects duplicates.",
            category = "Kotlin Collections"
        ),
        FillInTheBlankCase(
            id = "kc_associate",
            textWithBlanks = "To transform a List of objects into a Map using a key selector that might overwrite duplicate keys, use [blank]. To group items into a Map of Lists, use [blank].",
            options = listOf("associateBy", "groupBy", "associate", "filter"),
            correctAnswers = listOf("associateBy", "groupBy"),
            explanation = "associateBy builds a map where each key points to a single value (overwriting if keys duplicate). groupBy gathers all matching elements under the same key into a List.",
            category = "Kotlin Collections"
        ),
        MultipleChoiceCase(
            id = "co_dispatcher",
            question = "Which Coroutine Dispatcher is designed and optimized for offloading blocking I/O tasks (like network calls or database writes)?",
            options = listOf("Dispatchers.Main", "Dispatchers.Default", "Dispatchers.IO", "Dispatchers.Unconfined"),
            correctIndices = listOf(2),
            explanation = "Dispatchers.IO is backed by a shared pool of on-demand threads and is optimized for blocking I/O operations. Dispatchers.Default is optimized for CPU-intensive tasks.",
            category = "Kotlin Coroutines"
        ),
        MultipleChoiceCase(
            id = "co_launch_async",
            question = "What is the key difference between the launch and async coroutine builders?",
            options = listOf(
                "launch blocks the thread, async does not",
                "launch returns a Job and does not return a result, async returns a Deferred representing a future result",
                "launch is only used on the Main dispatcher",
                "async is cold, launch is hot"
            ),
            correctIndices = listOf(1),
            explanation = "launch is a 'fire-and-forget' builder that returns a Job. async returns a Deferred, which allows you to retrieve a result later by calling await().",
            category = "Kotlin Coroutines"
        ),
        MultipleChoiceCase(
            id = "co_delay_sleep",
            question = "What is the difference between Thread.sleep() and delay() inside a coroutine?",
            options = listOf(
                "They do the exact same thing under the hood",
                "Thread.sleep() blocks the current thread, delay() suspends the coroutine freeing the thread for other tasks",
                "delay() blocks the thread, Thread.sleep() does not",
                "delay() can only be called from the Main thread"
            ),
            correctIndices = listOf(1),
            explanation = "Thread.sleep() blocks the execution thread, stopping all other tasks on it. delay() is a suspend function that pauses the current coroutine but lets the underlying thread execute other coroutines.",
            category = "Kotlin Coroutines"
        ),
        SelfEvaluatedCase(
            id = "co_cancel",
            question = "Explain the difference between cancelling a specific coroutine Job and cancelling the entire CoroutineScope.",
            expectedAnswersCount = 2,
            solutions = listOf(
                "Cancelling a specific Job cancels that coroutine and its children recursively, but does not affect the parent Scope or siblings",
                "Cancelling a CoroutineScope permanently cancels all active child coroutines and prevents launching new ones in that scope"
            ),
            explanation = "job.cancel() terminates a specific branch of execution. scope.cancel() invalidates the entire scope, stopping all child coroutines and preventing further launches.",
            category = "Kotlin Coroutines"
        ),
        FillInTheBlankCase(
            id = "co_suspend",
            textWithBlanks = "A suspending function can be paused and resumed without [blank] the current thread, whereas a [blank] call halts thread execution until it completes.",
            options = listOf("blocking", "non-blocking", "suspending", "running"),
            correctAnswers = listOf("blocking", "blocking"),
            explanation = "Suspending releases the underlying thread to do other work while waiting. Blocking forces the thread to stay idle and wait.",
            category = "Kotlin Coroutines"
        ),
        MultipleChoiceCase(
            id = "fl_collect_latest",
            question = "What is the key difference between collect and collectLatest in Kotlin Flow?",
            options = listOf(
                "collect is asynchronous, collectLatest is synchronous",
                "collect processes every single emission to completion, while collectLatest cancels the collector block for the current value if a new value is emitted",
                "collectLatest is only for StateFlow, collect is for SharedFlow",
                "collectLatest is faster but unsafe"
            ),
            correctIndices = listOf(1),
            explanation = "collectLatest ensures that you are always processing the most recent value. If a new value is emitted while the collector block is still running, the block is cancelled and restarted with the new value.",
            category = "Kotlin Flow"
        ),
        SelfEvaluatedCase(
            id = "fl_statein_sharein",
            question = "Explain when to use stateIn vs shareIn when converting a cold Flow to a hot one.",
            expectedAnswersCount = 2,
            solutions = listOf(
                "stateIn: converts to StateFlow, requires an initial value, stores the latest state, and replays it to new collectors",
                "shareIn: converts to SharedFlow, does not require an initial value, allows configuring replay buffer size but does not hold a single state value"
            ),
            explanation = "stateIn exposes a single state value synchronously via .value (ideal for MVVM UI state). shareIn is used to broadcast event streams (ideal for navigation or toast messages).",
            category = "Kotlin Flow"
        ),
        FillInTheBlankCase(
            id = "kmp_work",
            textWithBlanks = "Kotlin Multiplatform shares core business logic across platforms by compiling to [blank] bytecode for Android/JVM, and using Kotlin/Native to compile to native code (like [blank]) for iOS.",
            options = listOf("JVM", "frameworks", "native", "JavaScript"),
            correctAnswers = listOf("JVM", "frameworks"),
            explanation = "KMP shares logic by compiling common code to platform-specific formats: JVM bytecode for Android, and native libraries/frameworks (like Objective-C/Swift compatible frameworks) for iOS.",
            category = "Android & KMP"
        )
    )

    init {
        filePath.parent?.let { parent ->
            if (!fileSystem.exists(parent)) {
                fileSystem.createDirectories(parent)
            }
        }
    }

    override suspend fun getCases(): List<Case> = mutex.withLock {
        if (!fileSystem.exists(filePath)) {
            val jsonStr = json.encodeToString(ListSerializer(CaseSerializer), defaultCases)
            fileSystem.write(filePath) {
                writeUtf8(jsonStr)
            }
            return defaultCases
        }

        return try {
            val jsonStr = fileSystem.read(filePath) {
                readUtf8()
            }
            val loaded = json.decodeFromString(ListSerializer(CaseSerializer), jsonStr)
            val missingDefaults = defaultCases.filter { def -> loaded.none { it.id == def.id } }
            if (missingDefaults.isNotEmpty()) {
                val merged = loaded + missingDefaults
                val updatedJsonStr = json.encodeToString(ListSerializer(CaseSerializer), merged)
                fileSystem.write(filePath) {
                    writeUtf8(updatedJsonStr)
                }
                merged
            } else {
                loaded
            }
        } catch (e: Exception) {
            e.printStackTrace()
            defaultCases
        }
    }

    override suspend fun saveCase(case: Case): Unit = mutex.withLock {
        val current = try {
            if (fileSystem.exists(filePath)) {
                val jsonStr = fileSystem.read(filePath) {
                    readUtf8()
                }
                json.decodeFromString(ListSerializer(CaseSerializer), jsonStr).toMutableList()
            } else {
                defaultCases.toMutableList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            defaultCases.toMutableList()
        }

        current.add(case)
        val jsonStr = json.encodeToString(ListSerializer(CaseSerializer), current)
        fileSystem.write(filePath) {
            writeUtf8(jsonStr)
        }
    }
}
