package mutate4kotlin.support

fun koverXml(packagePath: String, file: String, lines: Map<Int, Int>): String = buildString {
    append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n")
    append("<!DOCTYPE report PUBLIC \"-//JACOCO//DTD Report 1.1//EN\" \"report.dtd\">\n")
    append("<report name=\"kover\"><package name=\"$packagePath\"><sourcefile name=\"$file\">")
    lines.forEach { (line, covered) -> append("<line nr=\"$line\" mi=\"${if (covered > 0) 0 else 2}\" ci=\"$covered\" mb=\"0\" cb=\"0\"/>") }
    append("</sourcefile></package></report>\n")
}
