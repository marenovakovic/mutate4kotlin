package mutate4kotlin.coverage

import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.nio.file.Path
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

data class LineRecord(val coveredInstructions: Int, val missedInstructions: Int) {
    val covered: Boolean get() = coveredInstructions > 0
}

class KoverReport(private val files: Map<String, Map<Int, LineRecord>>) {
    fun linesFor(packageName: String, fileName: String): Map<Int, LineRecord>? {
        val directory = packageName.replace('.', '/')
        return files[if (directory.isEmpty()) fileName else "$directory/$fileName"]
    }

    companion object {
        fun parse(path: Path): KoverReport {
            val factory = DocumentBuilderFactory.newInstance()
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            factory.isXIncludeAware = false
            factory.isExpandEntityReferences = false
            val builder = factory.newDocumentBuilder()
            builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
            val document = builder.parse(path.toFile())
            val files = mutableMapOf<String, MutableMap<Int, LineRecord>>()
            val packages = document.getElementsByTagName("package")
            for (index in 0 until packages.length) {
                val packageElement = packages.item(index) as Element
                val directory = packageElement.getAttribute("name")
                for (sourceFile in children(packageElement, "sourcefile")) {
                    val name = sourceFile.getAttribute("name")
                    val key = if (directory.isEmpty()) name else "$directory/$name"
                    val lines = files.getOrPut(key) { mutableMapOf() }
                    for (line in children(sourceFile, "line")) {
                        val number = line.getAttribute("nr").toIntOrNull() ?: continue
                        val record = LineRecord(line.intAttribute("ci"), line.intAttribute("mi"))
                        lines.merge(number, record) { a, b ->
                            LineRecord(a.coveredInstructions + b.coveredInstructions, a.missedInstructions + b.missedInstructions)
                        }
                    }
                }
            }
            return KoverReport(files)
        }

        private fun Element.intAttribute(name: String): Int = getAttribute(name).toIntOrNull() ?: 0

        private fun children(parent: Element, tag: String): List<Element> {
            val nodes = parent.childNodes
            return (0 until nodes.length).map { nodes.item(it) }.filterIsInstance<Element>().filter { it.tagName == tag }
        }
    }
}
