package com.kochbananenchips.getreadydeck.repository

import com.kochbananenchips.getreadydeck.model.Case
import com.kochbananenchips.getreadydeck.model.CaseSerializer
import com.kochbananenchips.getreadydeck.model.MultipleChoiceCase
import com.kochbananenchips.getreadydeck.model.FillInTheBlankCase
import com.kochbananenchips.getreadydeck.model.ImageChoiceCase
import com.kochbananenchips.getreadydeck.model.ImageOption
import com.kochbananenchips.getreadydeck.model.SelfEvaluatedCase
import com.kochbananenchips.getreadydeck.model.VoiceCase
import com.kochbananenchips.getreadydeck.model.UniversalQuestion
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer
import okio.FileSystem
import okio.Path.Companion.toPath
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CaseRepository {
    suspend fun getQuestions(): List<UniversalQuestion>
    suspend fun saveQuestion(question: UniversalQuestion)
    suspend fun saveQuestions(questions: List<UniversalQuestion>)
    suspend fun deleteQuestion(id: String)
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
        ),
        MultipleChoiceCase(
            id = "an_fragment_constructor",
            question = "Why is it recommended to use only the default empty constructor to instantiate a Fragment?",
            options = listOf(
                "Custom constructors are not supported in Kotlin",
                "When Android recreates a Fragment (e.g. on orientation change), it calls the default constructor via reflection, causing custom arguments to be lost",
                "Using custom constructors makes the Fragment run 50% slower",
                "It is required by the Android Gradle Plugin to build successfully"
            ),
            correctIndices = listOf(1),
            explanation = "During state recreation (such as orientation changes or low-memory conditions), the OS recreates fragments by calling their default parameterless constructor. Any arguments passed via a custom constructor are lost. Using arguments bundles ensures they are correctly serialized and restored.",
            category = "Android Basics"
        ),
        MultipleChoiceCase(
            id = "an_ondestroy_only",
            question = "In which scenario can an Activity be destroyed (calling onDestroy()) without onPause() and onStop() ever being invoked?",
            options = listOf(
                "When you call finish() inside the Activity's onCreate() method",
                "When the device battery drops below 5%",
                "When the user locks the screen immediately after launching the app",
                "When the app process is killed by the system to reclaim memory"
            ),
            correctIndices = listOf(0),
            explanation = "If you call finish() inside onCreate(), the activity is immediately skipped to the destroyed state without passing through the started or resumed states, meaning onStart(), onResume(), onPause(), and onStop() are never invoked.",
            category = "Android Basics"
        ),
        MultipleChoiceCase(
            id = "an_singletask_launch",
            question = "What happens when you launch an Activity configured as singleTask when an instance of this Activity already exists in the backstack?",
            options = listOf(
                "A new instance is created and placed at the top of the stack",
                "The existing instance is brought to the top, and all activities on top of it are cleared (destroyed), delivering the intent via onNewIntent()",
                "The app crashes with a BackstackCollisionException",
                "The system ignores the launch request and keeps the current activity in focus"
            ),
            correctIndices = listOf(1),
            explanation = "With singleTask, the system checks if the activity already exists in a task. If it does, Android brings that activity to the top by destroying all activities that sit on top of it. The existing instance then receives the launch intent through onNewIntent().",
            category = "Android Basics"
        ),
        SelfEvaluatedCase(
            id = "an_context_types",
            question = "Explain what Context is in Android and list at least two differences between Application Context and Activity Context.",
            expectedAnswersCount = 3,
            solutions = listOf(
                "Context is a handle to the system environment providing access to resources, databases, preferences, and OS services",
                "Application Context is a singleton tied to the process lifecycle, while Activity Context is bound to the short-lived UI lifecycle",
                "Activity Context supports UI operations like showing dialogs or inflating layouts with themes, whereas Application Context cannot show dialogs",
                "Using Activity Context for long-lived objects (like singletons) causes memory leaks; Application Context is safe for those"
            ),
            explanation = "Context provides access to system services and app assets. Activity Context is linked to a UI lifecycle and should be used for UI/Theme-related tasks. Application Context lives as long as the app process, making it safe for background or singleton references without causing memory leaks.",
            category = "Android Basics"
        ),
        MultipleChoiceCase(
            id = "an_zygote_fork",
            question = "How does the Zygote process speed up the startup time of new Android applications?",
            options = listOf(
                "It compiles Kotlin to native assembly during device boot",
                "It forks itself to spawn new app processes, allowing them to share preloaded framework classes and resources in memory via copy-on-write",
                "It runs as a daemon thread that disables garbage collection during launch",
                "It runs activities directly in kernel space without loading a virtual machine"
            ),
            correctIndices = listOf(1),
            explanation = "Zygote starts at boot time, preloads framework classes and resources, and forks itself when a new app is launched. This provides a pre-warmed virtual machine process instantly and saves memory by sharing common pages via copy-on-write (COW).",
            category = "Android Advanced"
        ),
        MultipleChoiceCase(
            id = "an_service_thread",
            question = "On which thread does an Android Service run by default?",
            options = listOf(
                "A dedicated background worker thread pool managed by the system",
                "The main thread (UI thread) of its hosting process",
                "A random thread allocated dynamically by the thread pool executor",
                "The binder thread pool of the operating system"
            ),
            correctIndices = listOf(1),
            explanation = "By default, an Android Service runs entirely on the main (UI) thread of the application. It does not spawn its own thread. If you perform heavy operations inside a Service, you must manually run them on background threads to avoid Application Not Responding (ANR) errors.",
            category = "Android Advanced"
        ),
        MultipleChoiceCase(
            id = "an_shared_prefs",
            question = "What is the key difference between SharedPreferences.Editor's commit() and apply() methods?",
            options = listOf(
                "commit() encrypts the data, whereas apply() writes plain text",
                "commit() writes data synchronously to disk and returns a boolean; apply() writes to memory synchronously and pushes the disk write to an asynchronous background task, returning no value",
                "apply() was deprecated in API 21, and only commit() should be used in modern apps",
                "commit() requires a CoroutineScope to run, whereas apply() is blocking"
            ),
            correctIndices = listOf(1),
            explanation = "commit() writes its changes to disk synchronously, which can block the main thread and cause UI stuttering. apply() writes to memory immediately and schedules an asynchronous disk write, making it much safer to call from the UI thread.",
            category = "Android Advanced"
        ),
        SelfEvaluatedCase(
            id = "an_memory_leak_oom",
            question = "Describe the difference between a Memory Leak and an OutOfMemory (OOM) Error in Android.",
            expectedAnswersCount = 3,
            solutions = listOf(
                "A memory leak occurs when an unused object is held in memory by an active reference chain, preventing the garbage collector from reclaiming it",
                "An OutOfMemory error is a crash that occurs when the JVM has no more heap space left to allocate a new object",
                "Persistent memory leaks gradually fill up the heap space, eventually triggering an OutOfMemory error on subsequent allocations",
                "Memory leaks are diagnosed with tools like LeakCanary, while OOM is the crash consequence logged in analytics"
            ),
            explanation = "A Memory Leak is a reference bug where memory remains allocated but unreachable. OutOfMemory Error is the fatal JVM crash when the system runs out of heap space (often triggered by persistent leaks or loading massive assets like raw images at once).",
            category = "Memory & Performance"
        ),
        MultipleChoiceCase(
            id = "an_foreground_notification",
            question = "What is the primary requirement to run a Foreground Service in Android API 26+?",
            options = listOf(
                "It must run in a separate process configured in AndroidManifest.xml",
                "It must display a persistent, non-dismissible notification to the user to make them aware of the background work",
                "It must request the ACCESS_FINE_LOCATION permission",
                "It must only be started when the device is charging"
            ),
            correctIndices = listOf(1),
            explanation = "A Foreground Service represents background work that is important to the user. Android forces apps to display a persistent notification so users are aware of the background activity and resource usage.",
            category = "Android Advanced"
        ),
        VoiceCase(
            id = "vo_lifecycle",
            question = "Explain the complete lifecycle of an Android Activity from launch to destruction, listing key state changes.",
            solution = "When an Activity starts, onCreate() initializes the UI, onStart() makes it visible, and onResume() makes it interactive. When it loses focus, onPause() pauses animations or background tasks, onStop() hides the UI, and onDestroy() releases resources and destroys the Activity.",
            explanation = "The Activity lifecycle is managed by the OS using state transitions. Proper understanding of these callbacks is critical for managing UI state, system resources, and memory leaks.",
            category = "Android Basics"
        ),
        VoiceCase(
            id = "vo_dispatchers",
            question = "Describe the primary dispatchers available in Kotlin Coroutines and when you should use each one.",
            solution = "Dispatchers.Main is for UI operations. Dispatchers.IO is for blocking network or disk input/output tasks. Dispatchers.Default is optimized for CPU-heavy tasks like sorting lists or parsing JSON. Dispatchers.Unconfined starts the coroutine on the current thread but resumes it on whatever thread the suspension completed on.",
            explanation = "Choosing the right dispatcher is key to performance. Running disk operations on Dispatchers.Main freezes the UI, while running CPU-heavy sorting on Dispatchers.IO might exhaust background threads.",
            category = "Kotlin Coroutines"
        ),
        VoiceCase(
            id = "vo_viewmodel",
            question = "What is the role of a ViewModel in Android, and how does it survive configuration changes like screen rotation?",
            solution = "The ViewModel stores and manages UI-related data in a lifecycle-aware way. It survives configuration changes because it is retained in memory by the ViewModelStoreOwner (like the Activity or Fragment). When rotation occurs, the Activity is destroyed and recreated, but the ViewModelStore retains the same ViewModel instance.",
            explanation = "ViewModels separate UI data controller logic from views, preventing data loss during configuration changes and avoiding memory leaks by not keeping direct references to Views or Contexts.",
            category = "Android Architecture"
        ),
        VoiceCase(
            id = "vo_diffutil",
            question = "Explain how DiffUtil works in a RecyclerView Adapter and why it is preferred over notifyDataSetChanged().",
            solution = "DiffUtil calculates the difference between two lists using Eugene Myers' difference algorithm. It runs on a background thread and computes specific updates like items inserted, removed, or moved. It is preferred because it performs minimal updates with animations, whereas notifyDataSetChanged() invalidates the entire list, redraws every visible item, and destroys state/focus.",
            explanation = "DiffUtil improves performance significantly, especially for large lists, by executing precise UI mutations instead of a complete redraw.",
            category = "Android UI"
        ),
        VoiceCase(
            id = "vo_flow_vs_livedata",
            question = "Compare LiveData and Kotlin StateFlow. What are the key differences between them in Android development?",
            solution = "LiveData is lifecycle-aware and automatically stops observing when the lifecycle is inactive, and always runs on the main thread. StateFlow is a hot Flow from Kotlin Coroutines that requires a CoroutineScope to collect. StateFlow is not naturally lifecycle-aware, so it must be collected using repeatOnLifecycle or flowWithLifecycle API to prevent collecting data in the background.",
            explanation = "StateFlow is part of Kotlin Multiplatform and offers rich coroutine operator support, whereas LiveData is Android-specific and simpler but more limited.",
            category = "Kotlin Coroutines"
        ),
        VoiceCase(
            id = "vo_memory_leak",
            question = "What is a memory leak in Android, and what are some common causes and ways to detect them?",
            solution = "A memory leak happens when an unused object is retained in memory because a longer-lived object holds a reference to it, preventing GC. Common causes include holding activity contexts in singletons, registering listeners without unregistering, and non-static inner classes. We can detect them using tools like LeakCanary or Profiler.",
            explanation = "Memory leaks degrade application performance over time and eventually lead to OutOfMemoryErrors (OOM). Profiling and LeakCanary automate leak detection.",
            category = "Memory & Performance"
        )
    )

    init {
        filePath.parent?.let { parent ->
            if (!fileSystem.exists(parent)) {
                fileSystem.createDirectories(parent)
            }
        }
    }

    private fun saveQuestionsInternal(questions: List<UniversalQuestion>) {
        try {
            val jsonStr = json.encodeToString(ListSerializer(UniversalQuestion.serializer()), questions)
            fileSystem.write(filePath) {
                writeUtf8(jsonStr)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override suspend fun getQuestions(): List<UniversalQuestion> = mutex.withLock {
        if (!fileSystem.exists(filePath)) {
            val questions = defaultCases.map { case ->
                UniversalQuestion(
                    id = case.id,
                    category = case.category,
                    defaultType = case.type,
                    variants = mapOf(case.type to case)
                )
            }
            saveQuestionsInternal(questions)
            return@withLock questions
        }

        return try {
            val jsonStr = fileSystem.read(filePath) {
                readUtf8()
            }
            val loaded = try {
                json.decodeFromString(ListSerializer(UniversalQuestion.serializer()), jsonStr)
            } catch (e: Exception) {
                val legacyCases = json.decodeFromString(ListSerializer(CaseSerializer), jsonStr)
                val migrated = legacyCases.map { case ->
                    UniversalQuestion(
                        id = case.id,
                        category = case.category,
                        defaultType = case.type,
                        variants = mapOf(case.type to case)
                    )
                }
                saveQuestionsInternal(migrated)
                migrated
            }

            val defaultQuestions = defaultCases.map { case ->
                UniversalQuestion(
                    id = case.id,
                    category = case.category,
                    defaultType = case.type,
                    variants = mapOf(case.type to case)
                )
            }
            val missingDefaults = defaultQuestions.filter { def -> loaded.none { it.id == def.id } }
            if (missingDefaults.isNotEmpty()) {
                val merged = loaded + missingDefaults
                saveQuestionsInternal(merged)
                merged
            } else {
                loaded
            }
        } catch (e: Exception) {
            e.printStackTrace()
            defaultCases.map { case ->
                UniversalQuestion(
                    id = case.id,
                    category = case.category,
                    defaultType = case.type,
                    variants = mapOf(case.type to case)
                )
            }
        }
    }

    override suspend fun saveQuestion(question: UniversalQuestion): Unit = mutex.withLock {
        val current = try {
            if (fileSystem.exists(filePath)) {
                val jsonStr = fileSystem.read(filePath) {
                    readUtf8()
                }
                try {
                    json.decodeFromString(ListSerializer(UniversalQuestion.serializer()), jsonStr).toMutableList()
                } catch (e: Exception) {
                    val legacyCases = json.decodeFromString(ListSerializer(CaseSerializer), jsonStr)
                    legacyCases.map { case ->
                        UniversalQuestion(
                            id = case.id,
                            category = case.category,
                            defaultType = case.type,
                            variants = mapOf(case.type to case)
                        )
                    }.toMutableList()
                }
            } else {
                defaultCases.map { case ->
                    UniversalQuestion(
                        id = case.id,
                        category = case.category,
                        defaultType = case.type,
                        variants = mapOf(case.type to case)
                    )
                }.toMutableList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }

        current.removeAll { it.id == question.id }
        current.add(question)
        saveQuestionsInternal(current)
    }

    override suspend fun saveQuestions(questions: List<UniversalQuestion>): Unit = mutex.withLock {
        // Create backup copy of data first before modifying
        try {
            val backupPath = "$storageDir/cases.json.bak".toPath()
            if (fileSystem.exists(filePath)) {
                fileSystem.copy(filePath, backupPath)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val current = try {
            if (fileSystem.exists(filePath)) {
                val jsonStr = fileSystem.read(filePath) {
                    readUtf8()
                }
                try {
                    json.decodeFromString(ListSerializer(UniversalQuestion.serializer()), jsonStr).toMutableList()
                } catch (e: Exception) {
                    val legacyCases = json.decodeFromString(ListSerializer(CaseSerializer), jsonStr)
                    legacyCases.map { case ->
                        UniversalQuestion(
                            id = case.id,
                            category = case.category,
                            defaultType = case.type,
                            variants = mapOf(case.type to case)
                        )
                    }.toMutableList()
                }
            } else {
                defaultCases.map { case ->
                    UniversalQuestion(
                        id = case.id,
                        category = case.category,
                        defaultType = case.type,
                        variants = mapOf(case.type to case)
                    )
                }.toMutableList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }

        for (question in questions) {
            val existingIndex = current.indexOfFirst { it.id == question.id }
            if (existingIndex != -1) {
                current[existingIndex] = question
            } else {
                current.add(question)
            }
        }
        saveQuestionsInternal(current)
    }

    override suspend fun deleteQuestion(id: String): Unit = mutex.withLock {
        val current = try {
            if (fileSystem.exists(filePath)) {
                val jsonStr = fileSystem.read(filePath) {
                    readUtf8()
                }
                try {
                    json.decodeFromString(ListSerializer(UniversalQuestion.serializer()), jsonStr).toMutableList()
                } catch (e: Exception) {
                    val legacyCases = json.decodeFromString(ListSerializer(CaseSerializer), jsonStr)
                    legacyCases.map { case ->
                        UniversalQuestion(
                            id = case.id,
                            category = case.category,
                            defaultType = case.type,
                            variants = mapOf(case.type to case)
                        )
                    }.toMutableList()
                }
            } else {
                defaultCases.map { case ->
                    UniversalQuestion(
                        id = case.id,
                        category = case.category,
                        defaultType = case.type,
                        variants = mapOf(case.type to case)
                    )
                }.toMutableList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            mutableListOf()
        }

        current.removeAll { it.id == id }
        saveQuestionsInternal(current)
    }
}
