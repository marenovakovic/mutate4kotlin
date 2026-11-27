package mutate4kotlin.source

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FormLocatorTest {
    private fun forms(text: String): List<Form> = FormLocator.locate(KotlinParser.parse("Sample.kt", text)).forms

    private fun ids(text: String): List<String> = forms(text).map { it.id }

    @Test
    fun `names top-level and member declarations without line numbers`() {
        val ids = ids(
            """
            package a.b

            fun top(x: Int, vararg rest: String): Int = x
            fun String.shout(): String = this
            val limit = 3
            val String.size2: Int get() = length

            class Box(val v: Int = 0) {
                init { println(v) }
                constructor(s: String) : this(s.length)
                fun get(): Int = v
                fun get(scale: Int): Int = v * scale
                class Inner { fun deep(m: Map<String, Int>) = m }
                companion object { const val ONE = 1 }
            }

            enum class Color(val code: Int) { RED(1), GREEN(2) }
            object Registry { fun all() = 1 }
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                "fun:a.b#top(Int,...String)",
                "fun:a.b#String.shout()",
                "prop:a.b#limit",
                "prop:a.b#String.size2",
                "class:a.b.Box",
                "ctor:a.b.Box#primary",
                "init:a.b.Box#1",
                "ctor:a.b.Box#constructor(String)",
                "fun:a.b.Box#get()",
                "fun:a.b.Box#get(Int)",
                "class:a.b.Box.Inner",
                "fun:a.b.Box.Inner#deep(Map<String,Int>)",
                "class:a.b.Box.Companion",
                "prop:a.b.Box.Companion#ONE",
                "class:a.b.Color",
                "ctor:a.b.Color#primary",
                "entry:a.b.Color#RED",
                "entry:a.b.Color#GREEN",
                "class:a.b.Registry",
                "fun:a.b.Registry#all()",
                "file:Sample.kt",
            ),
            ids,
        )
    }

    @Test
    fun `repeated identities get occurrence suffixes`() {
        val ids = ids("fun f() = 1\nfun f() = 2\n")
        assertEquals(listOf("fun:f()", "fun:f()#2", "file:Sample.kt"), ids)
    }

    @Test
    fun `hash ignores whitespace, comments and line shifts`() {
        val first = forms("fun f(a: Int): Int {\n    return a + 1\n}\n").first()
        val second = forms("\n\n// moved down\nfun f(a: Int): Int {  /* note */ return a+1 }\n").first()
        assertEquals(first.id, second.id)
        assertEquals(first.hash, second.hash)
        assertNotEquals(first.startLine, second.startLine)
        assertNotEquals(first.hash, forms("fun f(a: Int): Int { return a - 1 }").first().hash)
    }

    @Test
    fun `class hash ignores member bodies`() {
        val before = forms("class C { fun a() = 1\n fun b() = 2 }").associateBy { it.id }
        val after = forms("class C { fun a() = 1\n fun b() = 3 }").associateBy { it.id }
        assertEquals(before.getValue("class:C").hash, after.getValue("class:C").hash)
        assertEquals(before.getValue("fun:C#a()").hash, after.getValue("fun:C#a()").hash)
        assertNotEquals(before.getValue("fun:C#b()").hash, after.getValue("fun:C#b()").hash)
    }

    @Test
    fun `local declarations and object literals belong to the enclosing form`() {
        val source = KotlinParser.parse(
            "Sample.kt",
            "fun outer(): Int {\n  fun inner() = 1\n  class Local { fun x() = 2 }\n  val o = object { fun y() = 3 }\n  return inner()\n}\n",
        )
        val located = FormLocator.locate(source)
        assertEquals(listOf("fun:outer()", "file:Sample.kt"), located.forms.map { it.id })
        val literal = source.text.indexOf("3")
        val element = source.file.findElementAt(literal)!!
        assertEquals("fun:outer()", located.ownerOf(element).id)
    }

    @Test
    fun `syntax errors are reported with a line`() {
        val error = assertFailsWith<SourceSyntaxException> { KotlinParser.parse("Bad.kt", "fun ok() = 1\nfun broken( {\n") }
        assertTrue(error.message!!.startsWith("Bad.kt:2"))
    }
}
